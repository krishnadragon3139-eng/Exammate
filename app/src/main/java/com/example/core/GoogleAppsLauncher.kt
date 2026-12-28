package com.example.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract

data class GoogleAppLink(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val packageName: String?,
    val fallbackUrl: String,
    val actionLabel: String
)

object GoogleAppsLauncher {
    val apps = listOf(
        GoogleAppLink("drive", "Google Drive", "Files & Cloud", "Open Drive or share study notes directly — no ExamMate login needed.", "com.google.android.apps.docs", "https://drive.google.com", "Open Drive"),
        GoogleAppLink("docs", "Google Docs", "Documents", "Open Docs or send formatted outlines straight via Android Share.", "com.google.android.apps.docs.editors.docs", "https://docs.google.com", "Open Docs"),
        GoogleAppLink("sheets", "Google Sheets", "Trackers", "Launch Sheets for marks trackers, study logs, or formulas.", "com.google.android.apps.docs.editors.sheets", "https://sheets.google.com", "Open Sheets"),
        GoogleAppLink("slides", "Google Slides", "Presentations", "Launch Slides to turn revision guides into decks.", "com.google.android.apps.docs.editors.slides", "https://slides.google.com", "Open Slides"),
        GoogleAppLink("notebooklm", "Google NotebookLM", "Research", "Open official NotebookLM on the web alongside ExamMate's offline Notebook studio.", null, "https://notebooklm.google.com", "Open Web"),
        GoogleAppLink("calendar", "Google Calendar", "Schedule", "Add exam dates & study sessions right into your Calendar app.", "com.google.android.calendar", "https://calendar.google.com", "Add Event"),
        GoogleAppLink("keep", "Google Keep", "Quick Notes", "Send study checklists or definitions straight to Google Keep.", "com.google.android.keep", "https://keep.google.com", "Open Keep"),
        GoogleAppLink("tasks", "Google Tasks", "To-Dos", "Open Tasks to track assignments alongside your local planner.", "com.google.android.apps.tasks", "https://tasks.google.com", "Open Tasks"),
        GoogleAppLink("gmail", "Gmail", "Email Drafts", "Launch Gmail composer for study emails without giving ExamMate inbox access.", "com.google.android.gm", "https://mail.google.com", "Compose"),
        GoogleAppLink("classroom", "Google Classroom", "Courses", "Open Classroom directly to check classes & homework.", "com.google.android.apps.classroom", "https://classroom.google.com", "Open Class"),
        GoogleAppLink("meet", "Google Meet", "Study Groups", "Join or start study group video calls securely in Meet.", "com.google.android.apps.tachyon", "https://meet.google.com", "Open Meet"),
        GoogleAppLink("youtube", "YouTube", "Video Learning", "Open YouTube lectures, then paste transcripts into ExamMate Notebooks.", "com.google.android.youtube", "https://www.youtube.com", "Open Video"),
        GoogleAppLink("search", "Google Search", "Web Research", "Search educational references on the web directly.", "com.google.android.googlequicksearchbox", "https://www.google.com", "Search Web"),
        GoogleAppLink("maps", "Google Maps", "Geography", "Explore maps for geography, history & location projects.", "com.google.android.apps.maps", "https://maps.google.com", "Open Maps")
    )

    fun launchApp(context: Context, link: GoogleAppLink) {
        val pm = context.packageManager
        val launchIntent = link.packageName?.let { pm.getLaunchIntentForPackage(it) }
        val finalIntent = launchIntent ?: Intent(Intent.ACTION_VIEW, Uri.parse(link.fallbackUrl))
        runCatching { context.startActivity(finalIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    fun addEventToCalendar(context: Context, title: String, description: String, startMillis: Long) {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.Events.DESCRIPTION, description)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startMillis + 3_600_000L)
        }
        runCatching { context.startActivity(intent) }
    }

    fun shareTextToGoogleApp(context: Context, subject: String, text: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching { context.startActivity(Intent.createChooser(shareIntent, "Send to Drive, Keep, Docs, Gmail...")) }
    }

    fun composeEmailDraft(context: Context, subject: String, body: String) {
        val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        runCatching { context.startActivity(Intent.createChooser(mailIntent, "Open Gmail / Email")) }
    }
}
