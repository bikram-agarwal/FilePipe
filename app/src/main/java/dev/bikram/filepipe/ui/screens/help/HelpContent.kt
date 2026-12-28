package dev.bikram.filepipe.ui.screens.help

enum class FaqInlineAction {
    OPEN_FOLDER_ACCESS_IN_SETTINGS,
    OPEN_APP_NOTIFICATION_SETTINGS,
}

data class FaqBodyLine(
    val text: String,
    val isBullet: Boolean,
    val isHeading: Boolean = false,
)

data class FaqSectionContent(
    val sectionId: String,
    val title: String,
    val showNotSureBanner: Boolean,
    val calloutBody: String?,
    val items: List<FaqItemContent>,
)

data class FaqItemContent(
    val id: String,
    val question: String,
    val body: List<FaqBodyLine>,
    val inlineActions: List<FaqInlineAction>,
    val searchHaystack: String,
)

private data class SectionOptions(
    val id: String,
    val showNotSureBanner: Boolean = false,
    val calloutBody: String? = null,
)

private data class ItemOptions(
    val id: String,
    val actions: List<FaqInlineAction> = emptyList(),
)

private val folderAccessAction = listOf(FaqInlineAction.OPEN_FOLDER_ACCESS_IN_SETTINGS)

private val notificationAndFolderAccessActions =
    listOf(
        FaqInlineAction.OPEN_APP_NOTIFICATION_SETTINGS,
        FaqInlineAction.OPEN_FOLDER_ACCESS_IN_SETTINGS,
    )

private val sectionOptionsByTitle =
    mapOf(
        "Fix common issues" to SectionOptions("fix_common_issues"),
        "Getting started" to SectionOptions("getting_started"),
        "Storage access modes" to SectionOptions("storage_access_modes", showNotSureBanner = true),
        "Managing rules" to SectionOptions("managing_rules"),
        "History & undo" to SectionOptions("history_undo"),
        "Automation & scheduling" to SectionOptions("automation_scheduling"),
        "Privacy & permissions" to SectionOptions("privacy_permissions"),
        "Backup & restore" to SectionOptions("backup_restore"),
        "Customization" to SectionOptions("customization"),
        "Offline flavor" to SectionOptions("offline_flavor"),
        // Simplified Chinese headings (matching docs/HELP.zh-CN.md). Keep the same IDs as English
        // so deep links, expand state, and search keyword mappings continue to work.
        "常见问题排查" to SectionOptions("fix_common_issues"),
        "快速入门" to SectionOptions("getting_started"),
        "存储访问模式" to SectionOptions("storage_access_modes", showNotSureBanner = true),
        "管理规则" to SectionOptions("managing_rules"),
        "历史与撤销" to SectionOptions("history_undo"),
        "自动化与定时" to SectionOptions("automation_scheduling"),
        "备份与恢复" to SectionOptions("backup_restore"),
        "个性化" to SectionOptions("customization"),
        "离线版" to SectionOptions("offline_flavor"),
    )

private val itemOptionsByTitle =
    mapOf(
        "Fix a rule that isn't working" to
            ItemOptions("rule_not_working", actions = folderAccessAction),
        "Fix \"Folders need attention\" errors" to
            ItemOptions("folder_access_denied", actions = folderAccessAction),
        "Can't add the Download folder?" to
            ItemOptions("cant_add_downloads_folder", actions = folderAccessAction),
        "Files not moving?" to
            ItemOptions("files_not_moving_automatically", actions = notificationAndFolderAccessActions),
        "All files access" to
            ItemOptions("storage_all_files", actions = folderAccessAction),
        "Selective access" to
            ItemOptions("storage_selective", actions = folderAccessAction),
        "How do I create a rule?" to ItemOptions("create_rule"),
        "What are templates?" to ItemOptions("templates"),
        "What are \"All files\" and \"No extension\" file types?" to ItemOptions("file_types_all_no_ext"),
        "How do I run a rule manually?" to ItemOptions("run_manually"),
        "Why is my rule skipping files?" to ItemOptions("rule_skipping_files"),
        "What does Delete do?" to ItemOptions("delete_operation"),
        "What does preview do?" to ItemOptions("what_preview_does"),
        "Can rules scan subfolders?" to ItemOptions("subfolders"),
        // Deep-linked from the rule editor's pattern box help icon (Screen.Faq.FOCUS_PATTERNS): keep
        // this id when rewording the heading.
        "How do include and exclude patterns work?" to ItemOptions("include_exclude_patterns"),
        "How do RegEx filters work?" to ItemOptions("regex_filters"),
        "How do regular expression (RegEx) filters work?" to ItemOptions("regex_filters"),
        "What is in History?" to ItemOptions("history_contents"),
        "How do I undo a rule run?" to ItemOptions("undo_run"),
        "How do scheduled rules work?" to ItemOptions("scheduled_rules"),
        "Not getting scheduled run notifications?" to
            ItemOptions("schedule_notifications", actions = notificationAndFolderAccessActions),
        "Why did my rule not run?" to
            ItemOptions("rule_did_not_run", actions = notificationAndFolderAccessActions),
        "Is my data private?" to ItemOptions("data_privacy"),
        "Why does FilePipe need storage access?" to
            ItemOptions("why_storage_access", actions = folderAccessAction),
        "What data does FilePipe store on my device?" to ItemOptions("what_data_stored"),
        "What gets backed up?" to ItemOptions("backup_contents"),
        "Can I schedule automatic backups?" to ItemOptions("scheduled_backup"),
        "What do I fix after restore?" to
            ItemOptions("permissions_after_restore", actions = folderAccessAction),
        "Theme and appearance" to ItemOptions("theme_appearance"),
        "Colors" to ItemOptions("colors"),
        "Visual effects" to ItemOptions("visual_effects"),
        "What's different in the Offline flavor" to ItemOptions("offline_flavor_differences"),
        // Simplified Chinese headings (matching docs/HELP.zh-CN.md) with matching English IDs.
        "修复无法正常工作的规则" to ItemOptions("rule_not_working", actions = folderAccessAction),
        "修复“文件夹需要注意”错误" to ItemOptions("folder_access_denied", actions = folderAccessAction),
        "无法添加下载文件夹？" to ItemOptions("cant_add_downloads_folder", actions = folderAccessAction),
        "文件没有移动？" to ItemOptions("files_not_moving_automatically", actions = notificationAndFolderAccessActions),
        "所有文件访问权限" to ItemOptions("storage_all_files", actions = folderAccessAction),
        "选择性访问" to ItemOptions("storage_selective", actions = folderAccessAction),
        "如何创建规则？" to ItemOptions("create_rule"),
        "什么是模板？" to ItemOptions("templates"),
        "“所有文件”和“无扩展名”是什么文件类型？" to ItemOptions("file_types_all_no_ext"),
        "如何手动运行规则？" to ItemOptions("run_manually"),
        "“包含伴随文件”是如何工作的？" to ItemOptions("include_sidecar_files"),
        "为什么规则跳过了文件？" to ItemOptions("rule_skipping_files"),
        "删除操作有什么作用？" to ItemOptions("delete_operation"),
        "预览有什么作用？" to ItemOptions("what_preview_does"),
        "规则可以扫描子文件夹吗？" to ItemOptions("subfolders"),
        "包含和排除模式是如何工作的？" to ItemOptions("include_exclude_patterns"),
        "正则表达式筛选是如何工作的？" to ItemOptions("regex_filters"),
        "历史记录里有什么？" to ItemOptions("history_contents"),
        "如何撤销规则运行？" to ItemOptions("undo_run"),
        "定时规则是如何工作的？" to ItemOptions("scheduled_rules"),
        "收不到定时运行通知？" to ItemOptions("schedule_notifications", actions = notificationAndFolderAccessActions),
        "为什么规则没有运行？" to ItemOptions("rule_did_not_run", actions = notificationAndFolderAccessActions),
        "备份包含哪些内容？" to ItemOptions("backup_contents"),
        "可以设置定时自动备份吗？" to ItemOptions("scheduled_backup"),
        "恢复后需要修复什么？" to ItemOptions("permissions_after_restore", actions = folderAccessAction),
        "主题与外观" to ItemOptions("theme_appearance"),
        "颜色" to ItemOptions("colors"),
        "视觉效果" to ItemOptions("visual_effects"),
        "离线版有什么不同" to ItemOptions("offline_flavor_differences"),
        "为什么规则图标有橙色/红色圆环？" to ItemOptions("rule_icon_ring"),
    )

fun parseHelpContent(markdown: String): List<FaqSectionContent> {
    val sections = mutableListOf<FaqSectionContent>()
    var sectionHeading: ParsedSectionHeading? = null
    val items = mutableListOf<FaqItemContent>()
    var itemHeading: ParsedItemHeading? = null
    val bodyLines = mutableListOf<String>()

    fun flushItem() {
        val heading = itemHeading ?: return
        val body = bodyLines.joinToString("\n").trim()
        items.add(
            FaqItemContent(
                id = heading.id,
                question = heading.title,
                body = body.toBodyLines(),
                inlineActions = heading.actions,
                searchHaystack = body,
            ),
        )
        itemHeading = null
        bodyLines.clear()
    }

    fun flushSection() {
        flushItem()
        val heading = sectionHeading ?: return
        if (items.isNotEmpty()) {
            sections.add(
                FaqSectionContent(
                    sectionId = heading.id,
                    title = heading.title,
                    showNotSureBanner = heading.showNotSureBanner,
                    calloutBody = heading.calloutBody,
                    items = items.toList(),
                ),
            )
        }
        sectionHeading = null
        items.clear()
    }

    markdown
        .lines()
        .forEach { rawLine ->
            val line = rawLine.trimEnd()
            when {
                line.startsWith("# ") -> {}

                line.startsWith("## ") -> {
                    flushSection()
                    sectionHeading = parseSectionHeading(line.removePrefix("## "))
                }

                line.startsWith("### ") -> {
                    flushItem()
                    itemHeading = parseItemHeading(line.removePrefix("### "))
                }

                line == "---" -> {}

                itemHeading != null -> {
                    bodyLines.add(line)
                }
            }
        }
    flushSection()
    return sections
}

private data class ParsedSectionHeading(
    val title: String,
    val id: String,
    val showNotSureBanner: Boolean,
    val calloutBody: String?,
)

private data class ParsedItemHeading(
    val title: String,
    val id: String,
    val actions: List<FaqInlineAction>,
)

private fun parseSectionHeading(rawHeading: String): ParsedSectionHeading {
    val title = rawHeading.trim()
    val options = sectionOptionsByTitle[title]
    return ParsedSectionHeading(
        title = title,
        id = options?.id ?: title.toHelpId(),
        showNotSureBanner = options?.showNotSureBanner ?: false,
        calloutBody = options?.calloutBody,
    )
}

private fun parseItemHeading(rawHeading: String): ParsedItemHeading {
    val title = rawHeading.trim()
    val options = itemOptionsByTitle[title]
    return ParsedItemHeading(
        title = title,
        id = options?.id ?: title.toHelpId(),
        actions = options?.actions.orEmpty(),
    )
}

private fun String.toBodyLines(): List<FaqBodyLine> =
    lineSequence()
        .map { line -> line.trim() }
        .filter { line -> line.isNotEmpty() && !line.startsWith("<!--") }
        .map { line -> line.toFaqBodyLine() }
        .filter { line -> line.text.isNotEmpty() }
        .toList()

private fun String.toFaqBodyLine(): FaqBodyLine =
    when {
        startsWith("#### ") -> FaqBodyLine(text = removePrefix("#### ").trim(), isBullet = false, isHeading = true)
        startsWith("- ") -> FaqBodyLine(text = removePrefix("- ").trim(), isBullet = true)
        else -> FaqBodyLine(text = this, isBullet = false)
    }

private fun String.toHelpId(): String =
    lowercase()
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
