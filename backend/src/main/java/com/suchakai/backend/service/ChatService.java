package com.suchakai.backend.service;

import com.suchakai.backend.client.GeminiClient;
import com.suchakai.backend.dto.ChatRequestDto;
import com.suchakai.backend.dto.ChatResponseDto;
import com.suchakai.backend.dto.SchemeDto;
import com.suchakai.backend.dto.SchemeMatchResultDto;
import com.suchakai.backend.dto.UserProfileDto;
import com.suchakai.backend.exception.BadRequestException;
import com.suchakai.backend.util.NumberFormatUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Personalized scheme chatbot service ported from app/api/chat/route.ts.
 * Uses Gemini systemInstruction + bounded per-session history, with deterministic rule-based fallback.
 */
@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);
    private static final int MAX_HISTORY_MESSAGES = 20;
    private static final int MAX_CONVERSATIONS = 500;

    private final SchemeMatchingService schemeMatchingService;
    private final GeminiClient geminiClient;

    private final Map<String, List<GeminiClient.ChatTurn>> conversationMemory =
            Collections.synchronizedMap(new LinkedHashMap<>(64, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, List<GeminiClient.ChatTurn>> eldest) {
                    return size() > MAX_CONVERSATIONS;
                }
            });

    public ChatService(SchemeMatchingService schemeMatchingService, GeminiClient geminiClient) {
        this.schemeMatchingService = schemeMatchingService;
        this.geminiClient = geminiClient;
    }

    public ChatResponseDto chat(ChatRequestDto request) {
        if (request == null
                || isBlank(request.message())
                || request.profile() == null
                || isBlank(request.conversationId())) {
            throw new BadRequestException("Message, profile, and conversationId are required");
        }

        String message = request.message();
        UserProfileDto profile = request.profile();
        String conversationId = request.conversationId();

        List<SchemeMatchResultDto> ranked = schemeMatchingService.matchProfile(profile).results();
        List<SchemeMatchResultDto> eligibleSchemes = ranked.stream()
                .filter(SchemeMatchResultDto::isEligible)
                .limit(10)
                .toList();

        List<ChatResponseDto.ChatSchemeSummaryDto> schemeSummaries = eligibleSchemes.stream()
                .map(r -> new ChatResponseDto.ChatSchemeSummaryDto(r.getScheme().getName(), r.getMatchScore()))
                .toList();

        List<GeminiClient.ChatTurn> historySnapshot = getHistorySnapshot(conversationId);

        String responseText;
        String source;

        if (geminiClient.isConfigured()) {
            try {
                String systemInstruction = buildSystemInstruction(profile, eligibleSchemes);
                responseText = geminiClient.generateChat(systemInstruction, historySnapshot, message);
                source = "gemini";
            } catch (Exception ex) {
                log.warn("Gemini API failed, falling back to rule-based response: {}", ex.getMessage());
                responseText = generateRuleBasedResponse(message, profile, eligibleSchemes);
                source = "rule_fallback";
            }
        } else {
            responseText = generateRuleBasedResponse(message, profile, eligibleSchemes);
            source = "rule_fallback";
        }

        appendTurn(conversationId, message, responseText);
        return new ChatResponseDto(responseText, source, schemeSummaries);
    }

    List<GeminiClient.ChatTurn> getHistorySnapshot(String conversationId) {
        synchronized (conversationMemory) {
            List<GeminiClient.ChatTurn> existing = conversationMemory.get(conversationId);
            return existing != null ? new ArrayList<>(existing) : Collections.emptyList();
        }
    }

    private void appendTurn(String conversationId, String userMessage, String modelReply) {
        synchronized (conversationMemory) {
            List<GeminiClient.ChatTurn> history = new ArrayList<>(
                    conversationMemory.getOrDefault(conversationId, Collections.emptyList())
            );
            history.add(new GeminiClient.ChatTurn("user", userMessage));
            history.add(new GeminiClient.ChatTurn("model", modelReply));
            if (history.size() > MAX_HISTORY_MESSAGES) {
                history = new ArrayList<>(history.subList(history.size() - MAX_HISTORY_MESSAGES, history.size()));
            }
            conversationMemory.put(conversationId, history);
        }
    }

    String buildSystemInstruction(UserProfileDto profile, List<SchemeMatchResultDto> eligibleSchemes) {
        String topSchemeNames = eligibleSchemes.stream()
                .map(r -> r.getScheme().getName())
                .filter(Objects::nonNull)
                .collect(Collectors.joining(", "));
        if (topSchemeNames.isBlank()) {
            topSchemeNames = "No schemes currently matched";
        }

        int income = profile.getAnnualIncome() != null ? profile.getAnnualIncome() : 0;

        return """
                You are SuchakAI, a friendly and knowledgeable assistant helping Indian citizens understand government schemes and subsidies.

                User Profile:
                - Name: %s
                - Age: %s years
                - State: %s
                - Category: %s
                - Occupation: %s
                - Education: %s
                - Annual Income: ₹%s
                - Eligible for: %s

                Your instructions:
                1. Provide personalized advice based on their specific profile and eligible schemes
                2. Focus on practical steps: what documents they need, where to apply, application deadlines
                3. Be encouraging but honest about eligibility constraints
                4. If they ask about a scheme they don't qualify for, gently explain why and suggest alternatives
                5. Always cite specific scheme names from their eligible list when relevant
                6. Keep responses concise (under 150 words) and easy to understand
                7. Use checkmarks (✓) for positive points and (⚠️) for important caveats
                8. Provide direct links to application portals when available
                9. If you don't have specific information, suggest they verify on the official scheme portal"""
                .formatted(
                        safe(profile.getName(), "Citizen"),
                        profile.getAge() != null ? profile.getAge() : 0,
                        safe(profile.getState(), "All India"),
                        safe(profile.getCategory(), "General"),
                        safe(profile.getOccupation(), "citizen"),
                        safe(profile.getEducation(), "unspecified"),
                        NumberFormatUtils.formatIndianNumber(income),
                        topSchemeNames
                );
    }

    String generateRuleBasedResponse(
            String question,
            UserProfileDto profile,
            List<SchemeMatchResultDto> eligibleSchemes
    ) {
        String q = question.toLowerCase(Locale.ROOT);
        String state = safe(profile.getState(), "India");
        String category = safe(profile.getCategory(), "General");
        String occupation = safe(profile.getOccupation(), "citizen");
        String occupationDisplay = occupation.replace("_", " ");
        int age = profile.getAge() != null ? profile.getAge() : 0;
        double incomeLakhs = (profile.getAnnualIncome() != null ? profile.getAnnualIncome() : 0) / 100000.0;
        String incomeLakhsStr = String.format(Locale.US, "%.1f", incomeLakhs);

        // PATTERN 1: List eligible schemes
        if ((q.contains("which") || q.contains("what") || q.contains("list") || q.contains("show") || q.contains("find"))
                && (q.contains("scheme") || q.contains("yojana") || q.contains("eligible")
                || q.contains("apply") || q.contains("match") || q.contains("can i"))) {
            int count = eligibleSchemes.size();
            if (count == 0) {
                return "I found no schemes matching your profile yet. But don't worry! You could become eligible for more schemes by:\n"
                        + "✓ Increasing your skills (for employment schemes)\n"
                        + "✓ Starting a business (for entrepreneurship schemes)\n"
                        + "✓ Moving to a state with more schemes for your category\n\n"
                        + "Visit our Opportunities page to explore all available schemes!";
            }

            String schemeList = eligibleSchemes.stream()
                    .limit(3)
                    .map(r -> "• " + r.getScheme().getName() + " (Score: " + r.getMatchScore() + "%)")
                    .collect(Collectors.joining("\n"));

            return "Great question! You're currently eligible for " + count + " schemes based on your "
                    + occupation + " status in " + state + ". Here are your top 3:\n\n"
                    + schemeList + "\n\n"
                    + "✓ All match your income level (₹" + incomeLakhsStr + "L) and " + category + " category.\n\n"
                    + "Click on each scheme card for detailed eligibility & application steps!";
        }

        // PATTERN 2: About a specific scheme
        SchemeDto mentionedScheme = findMentionedScheme(q, eligibleSchemes);
        if ((q.contains("about") || q.contains("tell") || q.contains("details") || q.contains("info")
                || q.contains("more") || q.contains("good for") || q.contains("suit")) && mentionedScheme != null) {
            boolean isEligible = eligibleSchemes.stream()
                    .filter(r -> Objects.equals(r.getScheme().getId(), mentionedScheme.getId()))
                    .findFirst()
                    .map(SchemeMatchResultDto::isEligible)
                    .orElse(false);

            String benefitsText = mentionedScheme.getBenefits() != null
                    ? mentionedScheme.getBenefits().stream().limit(2).collect(Collectors.joining(", "))
                    : "";
            String docsText = mentionedScheme.getRequiredDocuments() != null
                    ? mentionedScheme.getRequiredDocuments().stream().limit(2).collect(Collectors.joining(", "))
                    : "";

            return "**" + mentionedScheme.getName() + "**\n\n"
                    + "📋 Benefits: " + benefitsText + "\n"
                    + "💰 Amount: " + safe(mentionedScheme.getBenefitAmount(), "Varies") + "\n"
                    + "📝 Documents: " + docsText + "\n"
                    + "🌐 Apply via: " + safe(mentionedScheme.getPortalName(), "Official Portal") + "\n\n"
                    + (isEligible ? "✓ You are eligible for this scheme!" : "⚠️ You may not currently qualify. Check eligibility details.")
                    + "\n\nVisit **" + safe(mentionedScheme.getOfficialUrl(), "") + "** for more information.";
        }

        // PATTERN 3: How to apply
        if (q.contains("how") && (q.contains("apply") || q.contains("register") || q.contains("submit")
                || q.contains("process") || q.contains("procedure") || q.contains("steps"))) {
            if (eligibleSchemes.isEmpty()) {
                return "To apply for any scheme, you generally need:\n"
                        + "✓ Aadhaar Card\n"
                        + "✓ Income/Category Certificate\n"
                        + "✓ State domicile proof\n"
                        + "✓ Bank account linked to Aadhaar\n\n"
                        + "Visit the official scheme portal for exact documents. Which scheme are you interested in?";
            }

            SchemeDto topScheme = eligibleSchemes.get(0).getScheme();
            String docsText = topScheme.getRequiredDocuments() != null
                    ? topScheme.getRequiredDocuments().stream().limit(3).collect(Collectors.joining(", "))
                    : "";
            return "To apply for **" + topScheme.getName() + "**:\n\n"
                    + "✓ Documents needed: " + docsText + "\n"
                    + "✓ Mode: " + safe(topScheme.getApplicationMode(), "online") + "\n"
                    + "✓ Portal: " + safe(topScheme.getPortalName(), "Official Portal") + "\n\n"
                    + "Visit **" + safe(topScheme.getOfficialUrl(), "") + "** to start your application!\n\n"
                    + "⚠️ Keep your " + state + " domicile & category certificate ready.";
        }

        // PATTERN 4: Benefits/amount
        if (q.contains("benefit") || q.contains("how much") || q.contains("amount")
                || q.contains("money") || q.contains("get") || q.contains("receive")) {
            if (eligibleSchemes.isEmpty()) {
                return "Different schemes offer different benefits:\n"
                        + "💰 Cash transfers (₹2,000-₹12,000/year)\n"
                        + "🎓 Scholarships (tuition fee waivers)\n"
                        + "🏠 Subsidized loans (up to ₹10 lakhs)\n"
                        + "🏥 Health insurance coverage\n\n"
                        + "Explore schemes in your category to see what benefits align with your needs!";
            }

            SchemeDto topScheme = eligibleSchemes.get(0).getScheme();
            String benefitsLines = topScheme.getBenefits() != null
                    ? topScheme.getBenefits().stream().limit(2).map(b -> "✓ " + b).collect(Collectors.joining("\n"))
                    : "";
            return "**" + topScheme.getName() + "** offers:\n\n"
                    + benefitsLines + "\n\n"
                    + "Benefit amount: " + safe(topScheme.getBenefitAmount(), "Varies by category") + "\n\n"
                    + "You qualify because:\n"
                    + "✓ Domiciled in " + state + "\n"
                    + "✓ Occupation: " + occupationDisplay + "\n"
                    + "✓ Income: ₹" + incomeLakhsStr + "L (within limits)";
        }

        // PATTERN 5: Deadlines
        if (q.contains("deadline") || q.contains("when") || q.contains("date")
                || q.contains("time") || q.contains("soon") || q.contains("last date") || q.contains("closing")) {
            List<SchemeMatchResultDto> withDeadlines = eligibleSchemes.stream()
                    .filter(r -> r.getScheme().getDeadline() != null && !r.getScheme().getDeadline().isBlank())
                    .toList();
            if (withDeadlines.isEmpty()) {
                return "Most schemes accept applications year-round, but some have seasonal deadlines:\n\n"
                        + "✓ Check individual scheme pages for exact dates\n"
                        + "✓ Apply early to avoid last-minute issues\n"
                        + "✓ Set calendar reminders for deadlines\n\n"
                        + "Ready to apply? Pick a scheme from your eligible list!";
            }

            String deadlineSchemes = withDeadlines.stream()
                    .limit(2)
                    .map(r -> "• " + r.getScheme().getName() + ": " + r.getScheme().getDeadline())
                    .collect(Collectors.joining("\n"));
            return "Here are upcoming deadlines for your eligible schemes:\n\n"
                    + deadlineSchemes + "\n\n"
                    + "⚠️ Don't miss out! Apply soon to secure your benefits.";
        }

        // PATTERN 6: Eligibility/requirements
        if (q.contains("requirement") || q.contains("eligibility") || q.contains("qualify")
                || q.contains("who can") || q.contains("am i") || q.contains("section") || q.contains("criteria")) {
            if (eligibleSchemes.isEmpty()) {
                return "Your current profile:\n"
                        + "✓ Age: " + age + " years\n"
                        + "✓ State: " + state + "\n"
                        + "✓ Category: " + category + "\n"
                        + "✓ Occupation: " + occupationDisplay + "\n"
                        + "✓ Income: ₹" + incomeLakhsStr + "L\n\n"
                        + "No schemes matched yet. Try updating your profile or exploring broader categories!";
            }

            SchemeDto topScheme = eligibleSchemes.get(0).getScheme();
            SchemeDto.EligibilityDto elig = topScheme.getEligibility();
            String ageMin = elig != null && elig.getAgeMin() != null ? elig.getAgeMin().toString() : "No minimum";
            String ageMax = elig != null && elig.getAgeMax() != null ? elig.getAgeMax().toString() : "No maximum";
            String incomeCeiling = elig != null && elig.getIncomeMax() != null && elig.getIncomeMax() > 0
                    ? String.format(Locale.US, "%.1f", elig.getIncomeMax() / 100000.0)
                    : "No";

            return "You're eligible for **" + topScheme.getName() + "** because:\n\n"
                    + "✓ Age requirement: " + ageMin + "-" + ageMax + " (You: " + age + ")\n"
                    + "✓ Category: Includes " + category + "\n"
                    + "✓ Occupation: Covers " + occupationDisplay + "\n"
                    + "✓ Income ceiling: ₹" + incomeCeiling + "L (You: ₹" + incomeLakhsStr + "L)";
        }

        // PATTERN 7: Documents needed
        if (q.contains("document") || q.contains("paper") || q.contains("certificate")
                || q.contains("require") || q.contains("needed") || q.contains("aadhaar")) {
            if (eligibleSchemes.isEmpty()) {
                return "Common documents needed for scheme applications:\n"
                        + "✓ Aadhaar Card\n"
                        + "✓ Income Certificate\n"
                        + "✓ Category/Caste Certificate\n"
                        + "✓ Bank Account Details\n"
                        + "✓ Residence Proof\n\n"
                        + "Visit the official scheme portal to see exact requirements.";
            }

            SchemeDto topScheme = eligibleSchemes.get(0).getScheme();
            String docLines = topScheme.getRequiredDocuments() != null
                    ? topScheme.getRequiredDocuments().stream().limit(4).map(d -> "✓ " + d).collect(Collectors.joining("\n"))
                    : "";
            return "For **" + topScheme.getName() + "**, you'll need:\n\n"
                    + docLines + "\n\n"
                    + "⚠️ Ensure all documents are verified and issued in the current fiscal year.\n\n"
                    + "Upload them at: **" + safe(topScheme.getPortalName(), "Official Portal") + "**";
        }

        // Default personalized summary
        if (!eligibleSchemes.isEmpty()) {
            String schemeList = eligibleSchemes.stream()
                    .limit(2)
                    .map(r -> "• " + r.getScheme().getName() + " (" + r.getMatchScore() + "% match)")
                    .collect(Collectors.joining("\n"));
            return "I understand you're looking for information about government schemes!\n\n"
                    + "Based on your profile as a " + age + "-year-old " + occupationDisplay + " in " + state + ", I can help with:\n\n"
                    + schemeList + "\n\n"
                    + "You can ask me:\n"
                    + "✓ \"Tell me about [scheme name]\"\n"
                    + "✓ \"How do I apply?\"\n"
                    + "✓ \"What documents do I need?\"\n"
                    + "✓ \"What benefits will I get?\"\n\n"
                    + "What would you like to know?";
        }

        return "I'm here to help you discover and understand government schemes suited to your profile as a "
                + age + "-year-old " + occupationDisplay + " in " + state + ".\n\n"
                + "You can ask me:\n"
                + "✓ \"Which schemes am I eligible for?\"\n"
                + "✓ \"Tell me about [specific scheme]\"\n"
                + "✓ \"How do I apply?\"\n"
                + "✓ \"What benefits will I get?\"\n"
                + "✓ \"What documents do I need?\"\n\n"
                + "What would you like to know?";
    }

    private SchemeDto findMentionedScheme(String lowerQuestion, List<SchemeMatchResultDto> eligibleSchemes) {
        for (SchemeMatchResultDto result : eligibleSchemes) {
            SchemeDto scheme = result.getScheme();
            if (scheme != null && scheme.getName() != null
                    && lowerQuestion.contains(scheme.getName().toLowerCase(Locale.ROOT))) {
                return scheme;
            }
        }
        return null;
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private String safe(String value, String fallback) {
        return value != null && !value.isBlank() ? value : fallback;
    }
}
