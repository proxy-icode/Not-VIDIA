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
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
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
    private val mode: DeliveryMode,
    private val color: Color,
    private val size: Int = 16
) : Icon {
    override fun getIconWidth(): Int = size
    override fun getIconHeight(): Int = size

    override fun paintIcon(c: Component?, g: Graphics, x: Int, y: Int) {
        val g2 = g.create() as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g2.color = color

        if (mode == DeliveryMode.ONLINE) {
            val bodyW = (size * 0.62).toInt()
            val bodyH = (size * 0.54).toInt()
            val bodyY = y + (size - bodyH) / 2
            g2.fillRoundRect(x + 1, bodyY, bodyW, bodyH, 3, 3)

            val lensX = x + 1 + bodyW + 1
            val triX = intArrayOf(lensX, x + size - 1, x + size - 1)
            val triY = intArrayOf(y + size / 2, y + (size * 0.25).toInt(), y + (size * 0.75).toInt())
            g2.fillPolygon(triX, triY, 3)
        } else {
            val headR = (size * 0.34).toInt()
            val headX = x + (size - headR) / 2
            g2.fillOval(headX, y + 1, headR, headR)

            val bodyW = (size * 0.68).toInt()
            val bodyH = (size * 0.44).toInt()
            val bodyX = x + (size - bodyW) / 2
            val bodyY = y + headR + 3
            g2.fillArc(bodyX, bodyY, bodyW, bodyH * 2, 0, 180)
        }
        g2.dispose()
    }
}

class TTUI(
    private val repo: tt_db,
    initialDate: LocalDate = LocalDate.of(2026, 12, 3)
) : JFrame("University Timetable") {

    private var selectedDate: LocalDate = initialDate
    private val tabs = JTabbedPane()

    private val dayContainer = JPanel(BorderLayout())
    private val weekContainer = JPanel(BorderLayout())
    private val monthContainer = JPanel(BorderLayout())

    private val mandatoryFill = Color(219, 234, 254)
    private val mandatoryBorder = Color(37, 99, 235)
    private val mandatoryText = Color(30, 58, 138)

    private val dropInFill = Color(243, 244, 246)
    private val dropInBorder = Color(107, 114, 128)
    private val dropInText = Color(55, 65, 81)

    init {
        defaultCloseOperation = EXIT_ON_CLOSE
        size = Dimension(1100, 750)
        setLocationRelativeTo(null)
        layout = BorderLayout()

        add(buildLegendHeader(), BorderLayout.NORTH)

        tabs.font = Font("SansSerif", Font.BOLD, 14)
        tabs.addTab("Day View", dayContainer)
        tabs.addTab("Week View", weekContainer)
        tabs.addTab("Month View", monthContainer)
        add(tabs, BorderLayout.CENTER)

        refreshAllViews()
    }

    private fun buildLegendHeader(): JPanel {
        val header = JPanel(BorderLayout())
        header.background = Color.WHITE
        header.border = BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, Color(229, 231, 235)),
            EmptyBorder(12, 20, 12, 20)
        )

        val titleLabel = JLabel("Student Timetable")
        titleLabel.font = Font("SansSerif", Font.BOLD, 20)
        titleLabel.foreground = Color(17, 24, 39)
        header.add(titleLabel, BorderLayout.WEST)

        val legend = JPanel(FlowLayout(FlowLayout.RIGHT, 14, 0))
        legend.isOpaque = false

        legend.add(createLegendPill("Mandatory (Solid)", mandatoryFill, mandatoryBorder, mandatoryText, dashed = false))
        legend.add(createLegendPill("Drop-in (Dashed)", dropInFill, dropInBorder, dropInText, dashed = true))

        val inPersonBadge = JLabel("In-Person", DeliveryModeIcon(DeliveryMode.IN_PERSON, Color(55, 65, 81)), SwingConstants.LEFT)
        inPersonBadge.font = Font("SansSerif", Font.PLAIN, 12)
        legend.add(inPersonBadge)

        val onlineBadge = JLabel("Online", DeliveryModeIcon(DeliveryMode.ONLINE, Color(55, 65, 81)), SwingConstants.LEFT)
        onlineBadge.font = Font("SansSerif", Font.PLAIN, 12)
        legend.add(onlineBadge)

        header.add(legend, BorderLayout.EAST)
        return header
    }

    private fun createLegendPill(
        text: String,
        fill: Color,
        borderCol: Color,
        fg: Color,
        dashed: Boolean
    ): JLabel {
        val label = object : JLabel(text) {
            override fun paintComponent(g: Graphics) {
                super.paintComponent(g)
                val g2 = g.create() as Graphics2D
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
        label.font = Font("SansSerif", Font.BOLD, 12)
        label.foreground = fg
        label.isOpaque = true
        label.background = fill
        label.border = EmptyBorder(4, 10, 4, 10)
        return label
    }

    private fun refreshAllViews() {
        refreshDayView()
        refreshWeekView()
        refreshMonthView()
    }

    private fun buildNavBar(labelText: String, onPrev: () -> Unit, onToday: () -> Unit, onNext: () -> Unit): JPanel {
        val bar = JPanel(BorderLayout())
        bar.background = Color(249, 250, 251)
        bar.border = EmptyBorder(12, 20, 12, 20)

        val navButtons = JPanel(FlowLayout(FlowLayout.LEFT, 8, 0))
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

        val dateTitle = JLabel(labelText)
        dateTitle.font = Font("SansSerif", Font.BOLD, 16)
        dateTitle.foreground = Color(31, 41, 55)
        dateTitle.horizontalAlignment = SwingConstants.RIGHT

        bar.add(navButtons, BorderLayout.WEST)
        bar.add(dateTitle, BorderLayout.EAST)
        return bar
    }

    private fun refreshDayView() {
        dayContainer.removeAll()
        val formatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")
        val nav = buildNavBar(
            labelText = selectedDate.format(formatter),
            onPrev = { selectedDate = selectedDate.minusDays(1); refreshAllViews() },
            onToday = { selectedDate = LocalDate.of(2026, 12, 3); refreshAllViews() },
            onNext = { selectedDate = selectedDate.plusDays(1); refreshAllViews() }
        )
        dayContainer.add(nav, BorderLayout.NORTH)

        val listPanel = JPanel()
        listPanel.layout = BoxLayout(listPanel, BoxLayout.Y_AXIS)
        listPanel.background = Color.WHITE
        listPanel.border = EmptyBorder(16, 24, 24, 24)

        val lessons = repo.getLessonsForDay(selectedDate)
        if (lessons.isEmpty()) {
            val empty = JLabel("No lessons scheduled for this day.")
            empty.font = Font("SansSerif", Font.ITALIC, 14)
            empty.foreground = Color(107, 114, 128)
            listPanel.add(empty)
        } else {
            for (lesson in lessons) {
                listPanel.add(createLessonCard(lesson, compact = false))
                listPanel.add(Box.createVerticalStrut(12))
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
            labelText = "Week of ${monday.format(shortFmt)} – ${sunday.format(shortFmt)} ${sunday.year}",
            onPrev = { selectedDate = selectedDate.minusWeeks(1); refreshAllViews() },
            onToday = { selectedDate = LocalDate.of(2026, 12, 3); refreshAllViews() },
            onNext = { selectedDate = selectedDate.plusWeeks(1); refreshAllViews() }
        )
        weekContainer.add(nav, BorderLayout.NORTH)

        val weekLessons = repo.getLessonsForWeek(selectedDate)
        val grid = JPanel(GridLayout(1, 5, 10, 0))
        grid.background = Color(243, 244, 246)
        grid.border = EmptyBorder(12, 12, 12, 12)

        val weekdays = listOf(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY, DayOfWeek.FRIDAY
        )

        for ((index, dayOfWeek) in weekdays.withIndex()) {
            val colDate = monday.plusDays(index.toLong())
            val colPanel = JPanel(BorderLayout())
            colPanel.background = Color.WHITE
            colPanel.border = BorderFactory.createLineBorder(
                if (colDate == selectedDate) mandatoryBorder else Color(229, 231, 235),
                if (colDate == selectedDate) 2 else 1
            )

            val dayHeader = JLabel(
                "${dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.UK)} ${colDate.dayOfMonth}",
                SwingConstants.CENTER
            )
            dayHeader.font = Font("SansSerif", Font.BOLD, 13)
            dayHeader.border = EmptyBorder(8, 4, 8, 4)
            colPanel.add(dayHeader, BorderLayout.NORTH)

            val cardsStack = JPanel()
            cardsStack.layout = BoxLayout(cardsStack, BoxLayout.Y_AXIS)
            cardsStack.background = Color.WHITE
            cardsStack.border = EmptyBorder(6, 6, 6, 6)

            val dayItems = weekLessons[dayOfWeek].orEmpty()
            for (lesson in dayItems) {
                cardsStack.add(createLessonCard(lesson, compact = true))
                cardsStack.add(Box.createVerticalStrut(8))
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
            labelText = monthTitle,
            onPrev = { selectedDate = selectedDate.minusMonths(1); refreshAllViews() },
            onToday = { selectedDate = LocalDate.of(2026, 12, 3); refreshAllViews() },
            onNext = { selectedDate = selectedDate.plusMonths(1); refreshAllViews() }
        )
        monthContainer.add(nav, BorderLayout.NORTH)

        val monthLessons = repo.getLessonsForMonth(yearMonth.year, yearMonth.monthValue)
        val calendarWrapper = JPanel(BorderLayout())
        calendarWrapper.background = Color.WHITE
        calendarWrapper.border = EmptyBorder(10, 16, 16, 16)

        val dayNamesRow = JPanel(GridLayout(1, 7, 6, 0))
        dayNamesRow.isOpaque = false
        for (dow in DayOfWeek.values()) {
            val lbl = JLabel(dow.getDisplayName(TextStyle.SHORT, Locale.UK), SwingConstants.CENTER)
            lbl.font = Font("SansSerif", Font.BOLD, 12)
            lbl.foreground = Color(107, 114, 128)
            dayNamesRow.add(lbl)
        }
        calendarWrapper.add(dayNamesRow, BorderLayout.NORTH)

        val daysGrid = JPanel(GridLayout(0, 7, 6, 6))
        daysGrid.background = Color.WHITE
        daysGrid.border = EmptyBorder(8, 0, 0, 0)

        val firstOfMonth = yearMonth.atDay(1)
        val leadingBlanks = firstOfMonth.dayOfWeek.value - 1
        for (i in 0 until leadingBlanks) {
            val blank = JPanel()
            blank.background = Color(249, 250, 251)
            daysGrid.add(blank)
        }

        for (dayNum in 1..yearMonth.lengthOfMonth()) {
            val currentDate = yearMonth.atDay(dayNum)
            val lessonsOnDate = monthLessons[currentDate].orEmpty()

            val cell = JPanel(BorderLayout())
            cell.background = if (currentDate == selectedDate) Color(239, 246, 255) else Color.WHITE
            cell.border = BorderFactory.createLineBorder(
                if (currentDate == selectedDate) mandatoryBorder else Color(229, 231, 235),
                if (currentDate == selectedDate) 2 else 1
            )
            cell.cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)

            val numLabel = JLabel(" $dayNum")
            numLabel.font = Font("SansSerif", Font.BOLD, 12)
            cell.add(numLabel, BorderLayout.NORTH)

            val dotsPanel = JPanel(FlowLayout(FlowLayout.LEFT, 4, 2))
            dotsPanel.isOpaque = false
            for (lesson in lessonsOnDate) {
                val badge = JLabel(lesson.module.code)
                badge.font = Font("SansSerif", Font.BOLD, 10)
                badge.isOpaque = true
                if (lesson.attendanceType == AttendanceType.MANDATORY) {
                    badge.background = mandatoryFill
                    badge.foreground = mandatoryText
                } else {
                    badge.background = dropInFill
                    badge.foreground = dropInText
                }
                badge.border = EmptyBorder(2, 4, 2, 4)
                dotsPanel.add(badge)
            }
            cell.add(dotsPanel, BorderLayout.CENTER)

            cell.addMouseListener(object : MouseAdapter() {
                override fun mouseClicked(e: MouseEvent?) {
                    selectedDate = currentDate
                    refreshAllViews()
                    tabs.selectedIndex = 0
                }
            })

            daysGrid.add(cell)
        }

        calendarWrapper.add(daysGrid, BorderLayout.CENTER)
        monthContainer.add(calendarWrapper, BorderLayout.CENTER)
        monthContainer.revalidate()
        monthContainer.repaint()
    }

    private fun createLessonCard(lesson: Lesson, compact: Boolean): JPanel {
        val isMandatory = lesson.attendanceType == AttendanceType.MANDATORY
        val bg = if (isMandatory) mandatoryFill else dropInFill
        val borderCol = if (isMandatory) mandatoryBorder else dropInBorder
        val fg = if (isMandatory) mandatoryText else dropInText

        val card = object : JPanel(BorderLayout(8, 6)) {
            override fun paintComponent(g: Graphics) {
                super.paintComponent(g)
                val g2 = g.create() as Graphics2D
                g2.color = borderCol
                if (isMandatory) {
                    g2.stroke = BasicStroke(2f)
                    g2.drawRoundRect(1, 1, width - 3, height - 3, 10, 10)
                } else {
                    val dash = floatArrayOf(6f, 4f)
                    g2.stroke = BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, dash, 0f)
                    g2.drawRoundRect(1, 1, width - 3, height - 3, 10, 10)
                }
                g2.dispose()
            }
        }
        card.background = bg
        card.border = EmptyBorder(10, 12, 10, 12)
        card.maximumSize = Dimension(Int.MAX_VALUE, if (compact) 140 else 125)

        val topRow = JPanel(BorderLayout())
        topRow.isOpaque = false

        val timeAndCode = JLabel("${lesson.startTime}–${lesson.endTime}  •  ${lesson.module.code}")
        timeAndCode.font = Font("SansSerif", Font.BOLD, if (compact) 11 else 13)
        timeAndCode.foreground = fg
        topRow.add(timeAndCode, BorderLayout.WEST)

        val modeText = if (lesson.deliveryMode == DeliveryMode.ONLINE) "Online" else "In-Person"
        val modeLabel = JLabel(
            if (compact) "" else modeText,
            DeliveryModeIcon(lesson.deliveryMode, fg, size = if (compact) 14 else 16),
            SwingConstants.RIGHT
        )
        modeLabel.font = Font("SansSerif", Font.BOLD, 12)
        modeLabel.foreground = fg
        modeLabel.toolTipText = modeText
        topRow.add(modeLabel, BorderLayout.EAST)

        val titleLabel = JLabel(
            if (compact) lesson.sessionTitle else "${lesson.module.name}: ${lesson.sessionTitle}"
        )
        titleLabel.font = Font("SansSerif", Font.BOLD, if (compact) 12 else 15)
        titleLabel.foreground = Color(17, 24, 39)

        val bottomPanel = JPanel(BorderLayout(6, 4))
        bottomPanel.isOpaque = false

        val metaText = if (compact) {
            lesson.location
        } else {
            "${lesson.location}  •  ${lesson.module.lecturer}  •  ${if (isMandatory) "Mandatory" else "Drop-in"}"
        }
        val metaLabel = JLabel(metaText)
        metaLabel.font = Font("SansSerif", Font.PLAIN, if (compact) 11 else 12)
        metaLabel.foreground = Color(75, 85, 99)
        bottomPanel.add(metaLabel, BorderLayout.NORTH)

        if (lesson.deliveryMode == DeliveryMode.IN_PERSON) {
            val accessRow = JPanel(FlowLayout(FlowLayout.LEFT, 6, 0))
            accessRow.isOpaque = false

            val hasUrl = !lesson.accessibleMapUrl.isNullOrBlank()
            val mapBtn = JButton(if (hasUrl) "Accessible Entry Map" else "Add Entry Map")
            mapBtn.font = Font("SansSerif", Font.BOLD, if (compact) 10 else 11)
            mapBtn.cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
            mapBtn.toolTipText = lesson.accessibleMapUrl ?: "Click to set a map URL for the accessible entrance"
            mapBtn.addActionListener {
                if (hasUrl) {
                    openMapUrl(lesson.accessibleMapUrl!!)
                } else {
                    promptForAccessibleMap(lesson)
                }
            }
            accessRow.add(mapBtn)

            val editMapBtn = JButton("Edit URL")
            editMapBtn.font = Font("SansSerif", Font.PLAIN, if (compact) 10 else 11)
            editMapBtn.cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
            editMapBtn.addActionListener {
                promptForAccessibleMap(lesson)
            }
            accessRow.add(editMapBtn)

            if (!compact && !lesson.accessNotes.isNullOrBlank()) {
                val notesLbl = JLabel("Access: ${lesson.accessNotes}")
                notesLbl.font = Font("SansSerif", Font.ITALIC, 11)
                notesLbl.foreground = Color(30, 64, 175)
                accessRow.add(notesLbl)
            }

            bottomPanel.add(accessRow, BorderLayout.SOUTH)
        }

        card.add(topRow, BorderLayout.NORTH)
        card.add(titleLabel, BorderLayout.CENTER)
        card.add(bottomPanel, BorderLayout.SOUTH)
        return card
    }

    private fun openMapUrl(rawUrl: String) {
        try {
            val normalized = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
                rawUrl
            } else {
                "https://$rawUrl"
            }
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI(normalized))
            } else {
                JOptionPane.showMessageDialog(
                    this,
                    "Accessible Entry Map URL:\n$normalized",
                    "Map Link",
                    JOptionPane.INFORMATION_MESSAGE
                )
            }
        } catch (ex: Exception) {
            JOptionPane.showMessageDialog(
                this,
                "Could not open URL: ${ex.message}",
                "Invalid Map URL",
                JOptionPane.ERROR_MESSAGE
            )
        }
    }

    private fun promptForAccessibleMap(lesson: Lesson) {
        val urlInput = JOptionPane.showInputDialog(
            this,
            "Enter Google Maps / OpenStreetMap / AccessAble URL for ${lesson.location} accessible entrance:",
            lesson.accessibleMapUrl ?: ""
        ) ?: return

        val notesInput = JOptionPane.showInputDialog(
            this,
            "Optional step-free access note (e.g., 'Level entrance on west side, lift to Level 2'):",
            lesson.accessNotes ?: ""
        ) ?: lesson.accessNotes

        repo.updateAccessibleMap(lesson.id, urlInput.trim(), notesInput?.trim())
        refreshAllViews()
    }
}
