package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class GrowthDomain(
    val titleHe: String,
    val subtitleHe: String,
    val accentColor: Color,
    val icon: ImageVector
) {
    SELF_MASTERY(
        titleHe = "שליטה עצמית",
        subtitleHe = "משמעת, ניהול זמן, דחיית סיפוקים והתמודדות עם הסחות",
        accentColor = Color(0xFF38BDF8),
        icon = Icons.Rounded.Psychology
    ),
    LEARNING_GROWTH(
        titleHe = "למידה וצמיחה",
        subtitleHe = "ידע, קריאה, שפות, סקרנות ואתגרים חדשים",
        accentColor = Color(0xFF818CF8),
        icon = Icons.AutoMirrored.Rounded.MenuBook
    ),
    BODY_ENERGY(
        titleHe = "גוף ואנרגיה",
        subtitleHe = "פעילות גופנית, שינה, תזונה ואיזון מאמץ-מנוחה",
        accentColor = Color(0xFF22C55E),
        icon = Icons.Rounded.FitnessCenter
    ),
    CAREER_MONEY(
        titleHe = "קריירה וכסף",
        subtitleHe = "מטרות מקצועיות, מיומנויות, ניהול כספים ועצמאות",
        accentColor = Color(0xFFFBBF24),
        icon = Icons.Rounded.WorkOutline
    ),
    RELATIONSHIPS(
        titleHe = "מערכות יחסים",
        subtitleHe = "משפחה, חברים, תקשורת, הקשבה וקשרים משמעותיים",
        accentColor = Color(0xFFF472B6),
        icon = Icons.Rounded.People
    ),
    IDENTITY_MEANING(
        titleHe = "זהות ומשמעות",
        subtitleHe = "ערכים אישיים, ביטחון עצמי, בחירה עצמית וחזון",
        accentColor = Color(0xFFA78BFA),
        icon = Icons.Rounded.AutoAwesome
    );

    companion object {
        fun fromKey(key: String?): GrowthDomain {
            return entries.firstOrNull { it.name == key || it.titleHe == key } ?: SELF_MASTERY
        }
    }
}

enum class GoalHorizon(val titleHe: String) {
    SHORT("טווח קצר"),
    MEDIUM("טווח בינוני"),
    LONG("טווח ארוך");

    companion object {
        fun fromKey(key: String?): GoalHorizon {
            return entries.firstOrNull { it.name == key || it.titleHe == key } ?: SHORT
        }
    }
}

enum class MemoryCategory(val titleHe: String, val descriptionHe: String, val isUserConfirmedDefault: Boolean) {
    FACT("עובדה אישית", "עובדות ששיתפת לגבי חייך והשגרה שלך", true),
    VALUE("ערך אישי", "מה שחשוב לך ומנחה את ההחלטות שלך", true),
    STRENGTH("חוזקה", "יכולות ודברים שכבר הוכחת שאתה טוב בהם", true),
    IMPROVEMENT("תחום לשיפור", "מקומות שבחרת לחזק בהדרגה", true),
    LIFE_GOAL("מטרת חיים", "כיוון ארוך טווח ומשמעות", true),
    APPROVED_INSIGHT("תובנה מאושרת", "תובנה שבחנת ואישרת מתוך השיחות", true),
    COACH_HYPOTHESIS("השערה פתוחה של המאמן", "נקודת בדיקה של המאמן — לא עובדה עד שתאשר", false);

    companion object {
        fun fromKey(key: String?): MemoryCategory {
            return entries.firstOrNull { it.name == key } ?: FACT
        }
    }
}
