import java.awt.BasicStroke
import java.awt.BorderLayout
import java.awt.Color
import java.awt.Component
import java.awt.Cursor
import java.awt.Desktop
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Font
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.GridLayout
import java.awt.RenderingHints
import java.awt.Stroke
import java.net.URI
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import javax.swing.BorderFactory
import javax.swing.Box
import javax.swing.BoxLayout
import javax.swing.Icon
import javax.swing.JButton
import javax.swing.JFrame
import javax.swing.JLabel
import javax.swing.JOptionPane
import javax.swing.JPanel
import javax.swing.JScrollPane
import javax.swing.JTabbedPane
import javax.swing.SwingConstants
import javax.swing.border.EmptyBorder

class DeliveryModeIcon(
    private val mode: deli,
    private val color: Color,
    private val size: Int = 14
) : Icon {
    override fun getIconWidth(): Int = size
    override fun getIconHeight(): Int = size

    override fun paintIcon(c: Component?, g: Graphics, x: Int, y: Int) {
        val g2 = g.create() as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g2.color = color

        if (mode == deli.ONLINE) {
            val bodyW = (size * 0.62).toInt()
            val bodyH = (size * 0.56).toInt()
            val bodyX = x + 1
            val bodyY = y + (size - bodyH) / 2
            g2.fillRoundRect(bodyX, bodyY, bodyW, bodyH, 3, 3)

            val lensX = bodyX + bodyW + 1
            val triX = intArrayOf(lensX, x + size - 1, x + size - 1)
            val triY = intArrayOf(y + size / 2, bodyY + 1, bodyY + bodyH - 1)
            g2.fillPolygon(triX, triY, 3)
        } else {
            val headR = (size * 0.28).toInt()
            val headX = x + (size - headR * 2) / 2
            g2.fillOval(headX, y + 1, headR * 2, headR * 2)

            val bodyW = (size * 0.72).toInt()
            val bodyH = (size * 0.44).toInt()
            val bodyX = x + (size - bodyW) / 2
            val bodyY = y + headR * 2 + 2
            g2.fillArc(bodyX, bodyY, bodyW, bodyH * 2, 0, 180)
        }
        g2.dispose()
    }
}

class TTUI(
    private val repo: tt_repo,
    initialDate: LocalDate = LocalDate.of(2026, 12, 3)
) : JFrame("University Timetable") {

    private var selectedDate: LocalDate = initialDate

    private val tabs = JTabbedPane()
    private val dayContainer = JPanel(BorderLayout())
    private val weekContainer = JPanel(BorderLayout())
    private val monthContainer = JPanel(BorderLayout())

    private val mandatoryFill = Color(235, 244, 255)
    private val mandatoryBorder = Color(30, 102, 200)
    private val mandatoryText = Color(18, 56, 115)

    private val dropInFill = Color(248, 249, 250)
    private val dropInBorder = Color(130, 140, 150)
    private val dropInText = Color(60, 68, 76)

    init {
        defaultCloseOperation = EXIT_ON_CLOSE
        setSize(980, 680)
        setLocationRelativeTo(null)
        layout = BorderLayout()

        add(buildHeaderWithLegend(), BorderLayout.NORTH)

        tabs.font = Font("SansSerif", Font.BOLD, 13)
        tabs.addTab("Day View", dayContainer)
        tabs.addTab("Week View", weekContainer)
        tabs.addTab("Month View", monthContainer)
        add(tabs, BorderLayout.CENTER)

        refreshAllViews()
    }

    private fun buildHeaderWithLegend(): JPanel {
        val header = JPanel(BorderLayout())
        header.background = Color.WHITE
        header.border = BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, Color(220, 224, 230)),
            EmptyBorder(10, 16, 10, 16)
        )

        val titleLabel = JLabel("Student Timetable")
        titleLabel.font = Font("SansSerif", Font.BOLD, 18)
        titleLabel.foreground = Color(30, 35, 42)
        header.add(titleLabel, BorderLayout.WEST)

        val legend = JPanel(FlowLayout(FlowLayout.RIGHT, 14, 2))
        legend.isOpaque = false

        legend.add(createLegendSwatch("Mandatory", mandatoryFill, mandatoryBorder, dashed = false))
        legend.add(createLegendSwatch("Optional Drop-In", dropInFill, dropInBorder, dashed = true))

        val inPersonBadge = JLabel("In-Person", DeliveryModeIcon(deli.IN_PERSON, Color(55, 65, 81), 14), SwingConstants.LEFT)
        inPersonBadge.font = Font("SansSerif", Font.PLAIN, 12)
        legend.add(inPersonBadge)

        val onlineBadge = JLabel("Online", DeliveryModeIcon(deli.ONLINE, Color(55, 65, 81), 14), SwingConstants.LEFT)
        onlineBadge.font = Font("SansSerif", Font.PLAIN, 12)
        legend.add(onlineBadge)

        header.add(legend, BorderLayout.EAST)
        return header
    }

    private fun createLegendSwatch(text: String, fill: Color, borderCol: Color, dashed: Boolean): JPanel {
        val panel = object : JPanel(FlowLayout(FlowLayout.LEFT, 6, 2)) {
            override fun paintComponent(g: Graphics) {
                super.paintComponent(g)
                val g2 = g.create() as Graphics2D
                g2.color = fill
                g2.fillRect(0, 0, width - 1, height - 1)
                g2.color = borderCol
                if (dashed) {
                    val dash = floatArrayOf(4f, 3f)
                    g2.stroke = BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, dash, 0f)
                } else {
                    g2.stroke = BasicStroke(1.5f)
                }
                g2.drawRect(0, 0, width - 1, height - 1)
                g2.dispose()
            }
        }
        panel.isOpaque = false
        val label = JLabel(text)
        label.font = Font("SansSerif", Font.PLAIN, 12)
        panel.add(label)
        return panel
    }

    private fun buildNavBar(
        titleText: String,
        onPrev: () -> Unit,
        onToday: () -> Unit,
        onNext: () -> Unit
    ): JPanel {
        val bar = JPanel(BorderLayout())
        bar.background = Color(247, 248, 250)
        bar.border = EmptyBorder(8, 14, 8, 14)

        val navButtons = JPanel(FlowLayout(FlowLayout.LEFT, 6, 0))
        navButtons.isOpaque = false

        val prevBtn = JButton("< Prev")
        val todayBtn = JButton("Today")
        val nextBtn = JButton("Next >")

        prevBtn.addActionListener { onPrev() }
        todayBtn.addActionListener { onToday() }
        nextBtn.addActionListener { onNext() }

        navButtons.add(prevBtn)
        navButtons.add(todayBtn)
        navButtons.add(nextBtn)

        val dateTitle = JLabel(titleText, SwingConstants.CENTER)
        dateTitle.font = Font("SansSerif", Font.BOLD, 15)

        bar.add(navButtons, BorderLayout.WEST)
        bar.add(dateTitle, BorderLayout.CENTER)
        return bar
    }

    private fun refreshAllViews() {
        refreshDayView()
        refreshWeekView()
        refreshMonthView()
    }

    private fun refreshDayView() {
        dayContainer.removeAll()

        val formatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")
        val nav = buildNavBar(
            titleText = selectedDate.format(formatter),
            onPrev = {
                selectedDate = selectedDate.minusDays(1)
                refreshAllViews()
            },
            onToday = {
                selectedDate = LocalDate.of(2026, 12, 3)
                refreshAllViews()
            },
            onNext = {
                selectedDate = selectedDate.plusDays(1)
                refreshAllViews()
            }
        )
        dayContainer.add(nav, BorderLayout.NORTH)

        val listPanel = JPanel()
        listPanel.layout = BoxLayout(listPanel, BoxLayout.Y_AXIS)
        listPanel.background = Color.WHITE
        listPanel.border = EmptyBorder(12, 16, 12, 16)

        val day_items = repo.day_less(selectedDate)
        if (day_items.isEmpty()) {
            val empty = JLabel("No scheduled lessons or drop-ins for this day.")
            empty.font = Font("SansSerif", Font.ITALIC, 14)
            empty.foreground = Color.GRAY
            listPanel.add(empty)
        } else {
            for (item in day_items) {
                listPanel.add(createLessCard(item, compact = false))
                listPanel.add(Box.createVerticalStrut(10))
            }
        }

        dayContainer.add(JScrollPane(listPanel), BorderLayout.CENTER)
        dayContainer.revalidate()
        dayContainer.repaint()
    }

    private fun refreshWeekView() {
        weekContainer.removeAll()

        val monday = selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val sunday = selectedDate.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
        val shortFmt = DateTimeFormatter.ofPattern("d MMM")

        val nav = buildNavBar(
            titleText = "Week of ${monday.format(shortFmt)} – ${sunday.format(shortFmt)} ${sunday.year}",
            onPrev = {
                selectedDate = selectedDate.minusWeeks(1)
                refreshAllViews()
            },
            onToday = {
                selectedDate = LocalDate.of(2026, 12, 3)
                refreshAllViews()
            },
            onNext = {
                selectedDate = selectedDate.plusWeeks(1)
                refreshAllViews()
            }
        )
        weekContainer.add(nav, BorderLayout.NORTH)

        val week_items = repo.week_less(selectedDate)
        val grid = JPanel(GridLayout(1, 5, 8, 0))
        grid.background = Color(240, 242, 245)
        grid.border = EmptyBorder(10, 10, 10, 10)

        val weekdays = listOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY
        )

        for ((index, dayOfWeek) in weekdays.withIndex()) {
            val colDate = monday.plusDays(index.toLong())
            val colPanel = JPanel(BorderLayout())
            colPanel.background = Color.WHITE
            colPanel.border = BorderFactory.createLineBorder(
                if (colDate == selectedDate) mandatoryBorder else Color(215, 220, 228),
                if (colDate == selectedDate) 2 else 1
            )

            val dayHeader = JLabel(
                "${dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.UK)} ${colDate.dayOfMonth}",
                SwingConstants.CENTER
            )
            dayHeader.font = Font("SansSerif", Font.BOLD, 13)
            dayHeader.isOpaque = true
            dayHeader.background = if (colDate == selectedDate) mandatoryFill else Color(245, 247, 250)
            dayHeader.border = EmptyBorder(6, 4, 6, 4)
            colPanel.add(dayHeader, BorderLayout.NORTH)

            val cardsStack = JPanel()
            cardsStack.layout = BoxLayout(cardsStack, BoxLayout.Y_AXIS)
            cardsStack.background = Color.WHITE
            cardsStack.border = EmptyBorder(6, 6, 6, 6)

            val dayItems = week_items[dayOfWeek].orEmpty()
            for (item in dayItems) {
                cardsStack.add(createLessCard(item, compact = true))
                cardsStack.add(Box.createVerticalStrut(6))
            }

            colPanel.add(JScrollPane(cardsStack), BorderLayout.CENTER)
            grid.add(colPanel)
        }

        weekContainer.add(grid, BorderLayout.CENTER)
        weekContainer.revalidate()
        weekContainer.repaint()
    }

    private fun refreshMonthView() {
        monthContainer.removeAll()

        val yearMonth = YearMonth.from(selectedDate)
        val monthTitle = "${yearMonth.month.getDisplayName(TextStyle.FULL, Locale.UK)} ${yearMonth.year}"

        val nav = buildNavBar(
            titleText = monthTitle,
            onPrev = {
                selectedDate = selectedDate.minusMonths(1)
                refreshAllViews()
            },
            onToday = {
                selectedDate = LocalDate.of(2026, 12, 3)
                refreshAllViews()
            },
            onNext = {
                selectedDate = selectedDate.plusMonths(1)
                refreshAllViews()
            }
        )
        monthContainer.add(nav, BorderLayout.NORTH)

        val month_items = repo.month_less(yearMonth.year, yearMonth.monthValue)

        val calendarWrapper = JPanel(BorderLayout())
        calendarWrapper.border = EmptyBorder(8, 12, 12, 12)
        calendarWrapper.background = Color.WHITE

        val dayNamesRow = JPanel(GridLayout(1, 7, 4, 0))
        dayNamesRow.background = Color.WHITE
        for (dow in DayOfWeek.values()) {
            val lbl = JLabel(dow.getDisplayName(TextStyle.SHORT, Locale.UK), SwingConstants.CENTER)
            lbl.font = Font("SansSerif", Font.BOLD, 12)
            lbl.border = EmptyBorder(4, 0, 6, 0)
            dayNamesRow.add(lbl)
        }
        calendarWrapper.add(dayNamesRow, BorderLayout.NORTH)

        val daysGrid = JPanel(GridLayout(0, 7, 4, 4))
        daysGrid.background = Color(230, 233, 238)

        val firstOfMonth = yearMonth.atDay(1)
        val leadingBlanks = firstOfMonth.dayOfWeek.value - 1
        for (i in 0 until leadingBlanks) {
            val blank = JPanel()
            blank.background = Color(248, 249, 251)
            daysGrid.add(blank)
        }

        for (dayNum in 1..yearMonth.lengthOfMonth()) {
            val currentDate = yearMonth.atDay(dayNum)
            val date_items = month_items[currentDate].orEmpty()

            val cell = JPanel(BorderLayout())
            cell.background = if (currentDate == selectedDate) mandatoryFill else Color.WHITE
            cell.border = BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                    if (currentDate == selectedDate) mandatoryBorder else Color(215, 220, 228),
                    1
                ),
                EmptyBorder(4, 6, 4, 6)
            )
            cell.cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)

            val numLabel = JLabel(dayNum.toString())
            numLabel.font = Font("SansSerif", Font.BOLD, 12)
            cell.add(numLabel, BorderLayout.NORTH)

            val dotsPanel = JPanel()
            dotsPanel.layout = BoxLayout(dotsPanel, BoxLayout.Y_AXIS)
            dotsPanel.isOpaque = false

            for (item in date_items.take(3)) {
                val badge = JLabel("${item.start_time} ${item.module.code}")
                badge.font = Font("SansSerif", Font.PLAIN, 10)
                badge.foreground = if (item.att_type == att.MANDATORY) mandatoryText else dropInText
                dotsPanel.add(badge)
            }
            cell.add(dotsPanel, BorderLayout.CENTER)

            cell.addMouseListener(object : java.awt.event.MouseAdapter() {
                override fun mouseClicked(e: java.awt.event.MouseEvent?) {
                    selectedDate = currentDate
                    tabs.selectedIndex = 0
                    refreshAllViews()
                }
            })

            daysGrid.add(cell)
        }

        calendarWrapper.add(daysGrid, BorderLayout.CENTER)
        monthContainer.add(calendarWrapper, BorderLayout.CENTER)
        monthContainer.revalidate()
        monthContainer.repaint()
    }

    private fun createLessCard(item: less, compact: Boolean): JPanel {
        val isMandatory = item.att_type == att.MANDATORY
        val bg = if (isMandatory) mandatoryFill else dropInFill
        val borderCol = if (isMandatory) mandatoryBorder else dropInBorder
        val fg = if (isMandatory) mandatoryText else dropInText

        val card = object : JPanel(BorderLayout(4, 4)) {
            override fun paintComponent(g: Graphics) {
                super.paintComponent(g)
                val g2 = g.create() as Graphics2D
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
                g2.color = bg
                g2.fillRoundRect(0, 0, width - 1, height - 1, 8, 8)

                g2.color = borderCol
                val stroke: Stroke = if (isMandatory) {
                    BasicStroke(2f)
                } else {
                    BasicStroke(
                        1.6f,
                        BasicStroke.CAP_BUTT,
                        BasicStroke.JOIN_MITER,
                        10f,
                        floatArrayOf(6f, 4f),
                        0f
                    )
                }
                g2.stroke = stroke
                g2.drawRoundRect(1, 1, width - 3, height - 3, 8, 8)
                g2.dispose()
            }
        }
        card.isOpaque = false
        card.border = EmptyBorder(if (compact) 6 else 10, if (compact) 8 else 12, if (compact) 6 else 10, if (compact) 8 else 12)
        card.maximumSize = Dimension(Int.MAX_VALUE, if (compact) 115 else 145)

        val topRow = JPanel(BorderLayout())
        topRow.isOpaque = false

        val timeAndCode = JLabel("${item.start_time}–${item.end_time}  •  ${item.module.code}")
        timeAndCode.font = Font("SansSerif", Font.BOLD, if (compact) 11 else 13)
        timeAndCode.foreground = fg

        val modeText = if (item.deli_mode == deli.ONLINE) "Online" else "In-Person"
        val modeLabel = JLabel(
            if (compact) "" else modeText,
            DeliveryModeIcon(item.deli_mode, fg, if (compact) 12 else 14),
            SwingConstants.RIGHT
        )
        modeLabel.font = Font("SansSerif", Font.BOLD, 11)
        modeLabel.foreground = fg

        topRow.add(timeAndCode, BorderLayout.WEST)
        topRow.add(modeLabel, BorderLayout.EAST)
        card.add(topRow, BorderLayout.NORTH)

        val titleLabel = JLabel(
            if (compact) item.title else "${item.module.name}: ${item.title}"
        )
        titleLabel.font = Font("SansSerif", Font.PLAIN, if (compact) 11 else 14)
        titleLabel.foreground = Color(25, 30, 38)
        card.add(titleLabel, BorderLayout.CENTER)

        val bottomPanel = JPanel(BorderLayout())
        bottomPanel.isOpaque = false

        val metaText = if (compact) {
            item.location
        } else {
            val statusTag = if (isMandatory) "[Mandatory]" else "[Optional Drop-In]"
            "$statusTag  Location: ${item.location}  |  Lecturer: ${item.module.lecturer}"
        }
        val metaLabel = JLabel(metaText)
        metaLabel.font = Font("SansSerif", Font.PLAIN, if (compact) 10 else 12)
        metaLabel.foreground = Color(75, 85, 99)
        bottomPanel.add(metaLabel, BorderLayout.NORTH)

        if (!compact && item.deli_mode == deli.IN_PERSON) {
            val accessRow = JPanel(FlowLayout(FlowLayout.LEFT, 6, 2))
            accessRow.isOpaque = false

            val hasUrl = !item.accmap_url.isNullOrBlank()
            val mapBtn = JButton(if (hasUrl) "Accessible Entry Map" else "Add Entry Map")
            mapBtn.font = Font("SansSerif", Font.PLAIN, 11)
            mapBtn.margin = java.awt.Insets(2, 8, 2, 8)
            mapBtn.addActionListener {
                if (hasUrl) {
                    openUrlInBrowser(item.accmap_url!!)
                } else {
                    promptForAccMap(item)
                }
            }
            accessRow.add(mapBtn)

            if (hasUrl) {
                val editMapBtn = JButton("Edit URL")
                editMapBtn.font = Font("SansSerif", Font.PLAIN, 11)
                editMapBtn.margin = java.awt.Insets(2, 6, 2, 6)
                editMapBtn.addActionListener { promptForAccMap(item) }
                accessRow.add(editMapBtn)
            }

            if (!item.notes.isNullOrBlank()) {
                val notesLbl = JLabel("Access: ${item.notes}")
                notesLbl.font = Font("SansSerif", Font.ITALIC, 11)
                notesLbl.foreground = Color(22, 101, 52)
                accessRow.add(notesLbl)
            }

            bottomPanel.add(accessRow, BorderLayout.SOUTH)
        }

        card.add(bottomPanel, BorderLayout.SOUTH)
        return card
    }

    private fun openUrlInBrowser(rawUrl: String) {
        val normalized = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
            rawUrl
        } else {
            "https://$rawUrl"
        }
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(URI(normalized))
            }
        } catch (ex: Exception) {
            JOptionPane.showMessageDialog(
                this,
                "Could not open URL:\n$normalized\n(${ex.message})",
                "Link Error",
                JOptionPane.ERROR_MESSAGE
            )
        }
    }

    private fun promptForAccMap(item: less) {
        val urlInput = JOptionPane.showInputDialog(
            this,
            "Enter accessible building entry map URL for ${item.location}:",
            item.accmap_url ?: "https://www.leeds.ac.uk/campusmap"
        ) ?: return

        val notesInput = JOptionPane.showInputDialog(
            this,
            "Optional step-free entrance notes (e.g., ramp or lift location):",
            item.notes ?: ""
        )

        repo.map_update(item.id, urlInput.trim(), notesInput?.trim())
        refreshAllViews()
    }
}
