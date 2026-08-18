package com.example.data.model

enum class SourceType(val displayName: String, val iconName: String) {
    PDF("PDF Document", "pdf"),
    TXT("Text File", "txt"),
    MARKDOWN("Markdown", "markdown"),
    DOC("Document", "doc"),
    IMAGE("Image / Photo", "image"),
    AUDIO("Audio Recording", "audio"),
    WEBSITE("Website URL", "web"),
    YOUTUBE("YouTube Video", "youtube"),
    PASTE("Pasted Text", "paste")
}

enum class ProcessingStatus {
    PENDING,
    PROCESSING,
    READY,
    FAILED
}

data class Citation(
    val index: Int,
    val sourceId: Long,
    val sourceTitle: String,
    val pageOrSection: String = "",
    val excerpt: String = ""
)

enum class StudioToolType(val title: String, val description: String, val promptTemplate: String) {
    SUMMARY("Summary", "Concise executive overview of your sources", "Create a clear, structured summary synthesizing key ideas from these sources."),
    STUDY_GUIDE("Study Guide", "Structured study outline with review concepts", "Generate a comprehensive study guide with key concepts, definitions, and main themes."),
    FAQ("FAQ", "Frequently asked questions & detailed answers", "Generate a detailed FAQ (Frequently Asked Questions) with answers derived directly from these sources."),
    BRIEFING("Briefing Document", "Executive briefing with highlights & risks", "Create a high-level briefing memo outlining core takeaways, insights, and background from these sources."),
    KEY_POINTS("Key Points", "Bulleted bullet points of essential takeaways", "Extract the most essential key points and takeaways in clear, readable bullet format."),
    TIMELINE("Timeline", "Chronological sequence of events / steps", "Extract and organize events, progression milestones, or workflow steps chronologically from the sources."),
    GLOSSARY("Glossary", "Vocabulary terms & clear definitions", "Create a comprehensive glossary defining specialized terminology and concepts found in these sources."),
    AUDIO_OVERVIEW("Audio Overview", "Spoken narrative script & listening overview", "Create a conversational, engaging, highly informative single-narrator audio overview script explaining the material.");

    val displayName: String get() = title
}

data class QuizQuestion(
    val id: Int,
    val question: String,
    val options: List<String>,
    val correctOptionIndex: Int,
    val explanation: String
)

data class FlashcardItem(
    val id: Int,
    val front: String,
    val back: String,
    val hint: String = ""
)
