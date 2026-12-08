package com.neighborhood.client.ui;

import com.neighborhood.client.network.ClientSocketManager;
import com.neighborhood.common.PacketProtocol;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.regex.Pattern;

public class MeetingSchedulePanel extends JPanel {
    private static final Color DARK_GREEN = new Color(7, 62, 35);
    private static final Color ACTIVE_GREEN_BG = new Color(218, 242, 228);
    private static final Color MAIN_BG = new Color(250, 251, 250);
    private static final Color CARD_BG = Color.WHITE;
    private static final Color BORDER_GRAY = new Color(224, 228, 232);
    private static final Color TEXT_DARK = new Color(24, 30, 36);
    private static final Color TEXT_MUTED = new Color(108, 117, 125);

    // Màu trạng thái ô lịch (Đã qua / Còn trống / Đã lên lịch / Hôm nay)
    private static final Color PAST_DAY_BG = new Color(241, 243, 245);
    private static final Color PAST_DAY_FG = new Color(156, 163, 175);
    private static final Color SCHEDULED_BG = new Color(255, 243, 224);
    private static final Color SCHEDULED_BORDER = new Color(217, 119, 6);
    private static final Color SCHEDULED_TEXT = new Color(180, 83, 9);
    private static final Color TODAY_BORDER = new Color(22, 163, 74);

    private YearMonth currentYearMonth = YearMonth.now();
    private LocalDate selectedDate = LocalDate.now();
    private final Map<LocalDate, List<ScheduleItem>> scheduleMap = new HashMap<>();

    // Header & Calendar Grid
    private JLabel lblMainHeaderTitle, lblCalendarMonthTitle;
    private JPanel calendarGridPanel;

    // Form Đặt lịch họp mới (cột phải trên)
    private JTextField txtSelectedDate, txtStartTime, txtMeetingTitle;
    private JComboBox<String> cboFormat;
    private JTextArea txtAgenda;

    // Danh sách lịch họp trong tháng (cột phải dưới)
    private JLabel lblMonthlyListTitle;
    private JPanel monthlyListContainer;

    public MeetingSchedulePanel() {
        setLayout(new BorderLayout(0, 16));
        setBackground(MAIN_BG);
        setBorder(new EmptyBorder(20, 24, 20, 24));

        add(createTopHeader(), BorderLayout.NORTH);
        add(createBodySplit(), BorderLayout.CENTER);

        renderCalendarGrid();
        renderMonthlyScheduleList();
    }

    public void loadMonthSchedules() {
        ClientSocketManager.getInstance().sendRequest(
                PacketProtocol.build(PacketProtocol.GET_SCHEDULES,
                        String.valueOf(currentYearMonth.getYear()),
                        String.valueOf(currentYearMonth.getMonthValue()))
        );
    }

    private JPanel createTopHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);

        lblMainHeaderTitle = new JLabel(formatMainHeader(currentYearMonth));
        lblMainHeaderTitle.setFont(new Font("Segoe UI", Font.BOLD, 21));
        lblMainHeaderTitle.setForeground(TEXT_DARK);

        JLabel lblSub = new JLabel("Chọn ngày còn trống trên lịch để lên lịch họp mới và gửi thông báo tới các hộ gia đình");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(TEXT_MUTED);

        titleBox.add(lblMainHeaderTitle);
        titleBox.add(Box.createVerticalStrut(3));
        titleBox.add(lblSub);

        header.add(titleBox, BorderLayout.WEST);
        return header;
    }

    private JPanel createBodySplit() {
        JPanel split = new JPanel(new BorderLayout(18, 0));
        split.setOpaque(false);

        split.add(createLeftCalendarCard(), BorderLayout.CENTER);
        split.add(createRightSidebarCards(), BorderLayout.EAST);
        return split;
    }

    // ==================== CỘT TRÁI: LƯỚI LỊCH THÁNG ====================
    private JPanel createLeftCalendarCard() {
        RoundedPanel card = new RoundedPanel(14, CARD_BG, BORDER_GRAY);
        card.setLayout(new BorderLayout(0, 14));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));

        // Thanh điều hướng tháng + Chú thích màu
        JPanel calHeader = new JPanel(new BorderLayout());
        calHeader.setOpaque(false);

        JPanel monthNav = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        monthNav.setOpaque(false);

        JButton btnPrevMonth = createMiniNavButton("◀");
        JButton btnNextMonth = createMiniNavButton("▶");

        String todayStr = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM"));
        lblCalendarMonthTitle = new JLabel("📅  Tháng " + currentYearMonth.getMonthValue() + " năm " + currentYearMonth.getYear() + "  (Hôm nay: " + todayStr + ")");
        lblCalendarMonthTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblCalendarMonthTitle.setForeground(TEXT_DARK);

        btnPrevMonth.addActionListener(e -> changeMonth(-1));
        btnNextMonth.addActionListener(e -> changeMonth(1));

        monthNav.add(btnPrevMonth);
        monthNav.add(lblCalendarMonthTitle);
        monthNav.add(btnNextMonth);

        // Chú thích (Legend): Đã qua / Còn trống / Đã lên lịch
        JPanel legendRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 4));
        legendRow.setOpaque(false);
        legendRow.add(createLegendItem(PAST_DAY_BG, BORDER_GRAY, "Đã qua"));
        legendRow.add(createLegendItem(Color.WHITE, BORDER_GRAY, "Còn trống"));
        legendRow.add(createLegendItem(SCHEDULED_BG, SCHEDULED_BORDER, "Đã lên lịch"));

        calHeader.add(monthNav, BorderLayout.WEST);
        calHeader.add(legendRow, BorderLayout.EAST);

        // Tiêu đề các thứ trong tuần (Thứ 2 -> Chủ nhật)
        JPanel centerWrapper = new JPanel(new BorderLayout(0, 8));
        centerWrapper.setOpaque(false);

        JPanel weekDaysRow = new JPanel(new GridLayout(1, 7, 8, 0));
        weekDaysRow.setOpaque(false);
        String[] dayNames = {"Thứ 2", "Thứ 3", "Thứ 4", "Thứ 5", "Thứ 6", "Thứ 7", "Chủ nhật"};
        for (int i = 0; i < dayNames.length; i++) {
            JLabel lblDay = new JLabel(dayNames[i], SwingConstants.CENTER);
            lblDay.setFont(new Font("Segoe UI", Font.BOLD, 12));
            lblDay.setForeground(i == 6 ? new Color(220, 38, 38) : TEXT_MUTED);
            weekDaysRow.add(lblDay);
        }

        calendarGridPanel = new JPanel(new GridLayout(6, 7, 8, 8));
        calendarGridPanel.setOpaque(false);

        centerWrapper.add(weekDaysRow, BorderLayout.NORTH);
        centerWrapper.add(calendarGridPanel, BorderLayout.CENTER);

        card.add(calHeader, BorderLayout.NORTH);
        card.add(centerWrapper, BorderLayout.CENTER);
        return card;
    }

    private JButton createMiniNavButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI Symbol", Font.BOLD, 11));
        btn.setBackground(Color.WHITE);
        btn.setForeground(TEXT_DARK);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(30, 28));
        btn.setBorder(BorderFactory.createLineBorder(BORDER_GRAY, 1, true));
        return btn;
    }

    private JPanel createLegendItem(Color boxBg, Color boxBorder, String label) {
        JPanel item = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        item.setOpaque(false);
        RoundedPanel swatch = new RoundedPanel(4, boxBg, boxBorder);
        swatch.setPreferredSize(new Dimension(13, 13));
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lbl.setForeground(TEXT_MUTED);
        item.add(swatch);
        item.add(lbl);
        return item;
    }

    private void changeMonth(int delta) {
        currentYearMonth = currentYearMonth.plusMonths(delta);
        lblMainHeaderTitle.setText(formatMainHeader(currentYearMonth));
        String todayStr = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM"));
        lblCalendarMonthTitle.setText("📅  Tháng " + currentYearMonth.getMonthValue() + " năm " + currentYearMonth.getYear() + "  (Hôm nay: " + todayStr + ")");
        loadMonthSchedules();
        renderCalendarGrid();
        renderMonthlyScheduleList();
    }

    private void renderCalendarGrid() {
        calendarGridPanel.removeAll();
        LocalDate firstDay = currentYearMonth.atDay(1);
        int startCol = firstDay.getDayOfWeek().getValue() - 1; // Thứ 2 = 0 ... Chủ nhật = 6
        int daysInMonth = currentYearMonth.lengthOfMonth();
        LocalDate today = LocalDate.now();

        for (int cell = 0; cell < 42; cell++) {
            int dayNum = cell - startCol + 1;
            if (dayNum < 1 || dayNum > daysInMonth) {
                RoundedPanel emptyCell = new RoundedPanel(10, new Color(247, 248, 249), new Color(238, 240, 242));
                calendarGridPanel.add(emptyCell);
                continue;
            }

            LocalDate cellDate = currentYearMonth.atDay(dayNum);
            boolean isPast = cellDate.isBefore(today);
            boolean isToday = cellDate.equals(today);
            boolean isSelected = cellDate.equals(selectedDate);
            List<ScheduleItem> items = scheduleMap.getOrDefault(cellDate, Collections.emptyList());
            boolean hasSchedule = !items.isEmpty();

            Color bg = Color.WHITE;
            Color border = BORDER_GRAY;
            if (hasSchedule) {
                bg = SCHEDULED_BG;
                border = SCHEDULED_BORDER;
            } else if (isPast) {
                bg = PAST_DAY_BG;
            }
            if (isToday) {
                border = TODAY_BORDER;
            }
            if (isSelected && !hasSchedule) {
                bg = ACTIVE_GREEN_BG;
                border = DARK_GREEN;
            }

            RoundedPanel dayCard = new RoundedPanel(10, bg, border);
            dayCard.setLayout(new BorderLayout(0, 4));
            dayCard.setBorder(new EmptyBorder(7, 9, 7, 9));

            JPanel topDayRow = new JPanel(new BorderLayout());
            topDayRow.setOpaque(false);
            JLabel lblDayNum = new JLabel(String.format("%02d", dayNum));
            lblDayNum.setFont(new Font("Segoe UI", Font.BOLD, 12));
            lblDayNum.setForeground(hasSchedule ? SCHEDULED_TEXT : (isPast ? PAST_DAY_FG : TEXT_DARK));
            topDayRow.add(lblDayNum, BorderLayout.WEST);

            if (hasSchedule) {
                JLabel lblCalIcon = new JLabel("📅");
                lblCalIcon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 11));
                topDayRow.add(lblCalIcon, BorderLayout.EAST);
            }

            dayCard.add(topDayRow, BorderLayout.NORTH);

            if (hasSchedule) {
                ScheduleItem first = items.get(0);
                JPanel infoCol = new JPanel();
                infoCol.setLayout(new BoxLayout(infoCol, BoxLayout.Y_AXIS));
                infoCol.setOpaque(false);

                JLabel lblTime = new JLabel(first.startTime);
                lblTime.setFont(new Font("Consolas", Font.BOLD, 11));
                lblTime.setForeground(SCHEDULED_TEXT);

                JLabel lblTitle = new JLabel(first.title);
                lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 11));
                lblTitle.setForeground(SCHEDULED_TEXT);

                infoCol.add(Box.createVerticalGlue());
                infoCol.add(lblTime);
                infoCol.add(lblTitle);
                dayCard.add(infoCol, BorderLayout.SOUTH);
            } else if (isToday) {
                JLabel lblTodayTag = new JLabel("Hôm nay");
                lblTodayTag.setFont(new Font("Segoe UI", Font.BOLD, 11));
                lblTodayTag.setForeground(TODAY_BORDER);
                dayCard.add(lblTodayTag, BorderLayout.SOUTH);
            }

            if (!isPast || hasSchedule) {
                dayCard.setCursor(new Cursor(Cursor.HAND_CURSOR));
                dayCard.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        selectedDate = cellDate;
                        txtSelectedDate.setText(cellDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
                        if (hasSchedule) {
                            ScheduleItem s = items.get(0);
                            txtStartTime.setText(s.startTime);
                            cboFormat.setSelectedItem(s.format);
                            txtMeetingTitle.setText(s.title);
                            txtAgenda.setText(s.agenda);
                        }
                        renderCalendarGrid();
                    }
                });
            }

            calendarGridPanel.add(dayCard);
        }

        calendarGridPanel.revalidate();
        calendarGridPanel.repaint();
    }

    // ==================== CỘT PHẢI: ĐẶT LỊCH MỚI & DANH SÁCH LỊCH TRONG THÁNG ====================
    private JPanel createRightSidebarCards() {
        JPanel rightCol = new JPanel();
        rightCol.setLayout(new BoxLayout(rightCol, BoxLayout.Y_AXIS));
        rightCol.setOpaque(false);
        rightCol.setPreferredSize(new Dimension(330, 0));

        rightCol.add(createNewScheduleFormCard());
        rightCol.add(Box.createVerticalStrut(16));
        rightCol.add(createMonthlySchedulesListCard());
        return rightCol;
    }

    private JPanel createNewScheduleFormCard() {
        RoundedPanel card = new RoundedPanel(14, CARD_BG, BORDER_GRAY);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 420));

        JLabel lblFormTitle = new JLabel("Đặt lịch họp mới");
        lblFormTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblFormTitle.setForeground(TEXT_DARK);
        lblFormTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        txtSelectedDate = createStyledTextField(selectedDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        txtSelectedDate.setEditable(false);

        JPanel timeFormatRow = new JPanel(new GridLayout(1, 2, 10, 0));
        timeFormatRow.setOpaque(false);
        timeFormatRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        timeFormatRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));

        txtStartTime = createStyledTextField("20:00");
        cboFormat = new JComboBox<>(new String[]{"Trực tuyến (UDP)", "Nhà văn hóa tổ", "Kết hợp (Nhà VH & UDP)"});
        cboFormat.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cboFormat.setBackground(Color.WHITE);
        cboFormat.setPreferredSize(new Dimension(0, 34));

        timeFormatRow.add(wrapField("Giờ bắt đầu", txtStartTime));
        timeFormatRow.add(wrapField("Hình thức", cboFormat));

        txtMeetingTitle = createStyledTextField("");
        txtMeetingTitle.putClientProperty("JTextField.placeholderText", "Ví dụ: Họp triển khai vệ sinh môi trường");

        txtAgenda = new JTextArea(3, 20);
        txtAgenda.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        txtAgenda.setLineWrap(true);
        txtAgenda.setWrapStyleWord(true);
        txtAgenda.setBorder(new EmptyBorder(6, 10, 6, 10));
        JScrollPane agendaScroll = new JScrollPane(txtAgenda);
        agendaScroll.setBorder(BorderFactory.createLineBorder(BORDER_GRAY, 1, true));
        agendaScroll.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton btnConfirm = new JButton("Xác nhận đặt lịch & Thông báo");
        btnConfirm.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnConfirm.setBackground(DARK_GREEN);
        btnConfirm.setForeground(Color.WHITE);
        btnConfirm.setFocusPainted(false);
        btnConfirm.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnConfirm.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnConfirm.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        btnConfirm.setPreferredSize(new Dimension(0, 38));
        btnConfirm.addActionListener(e -> submitNewSchedule());

        card.add(lblFormTitle);
        card.add(Box.createVerticalStrut(12));
        card.add(wrapField("Ngày họp đã chọn", txtSelectedDate));
        card.add(Box.createVerticalStrut(10));
        card.add(timeFormatRow);
        card.add(Box.createVerticalStrut(10));
        card.add(wrapField("Tiêu đề cuộc họp", txtMeetingTitle));
        card.add(Box.createVerticalStrut(10));
        card.add(wrapField("Nội dung dự kiến", agendaScroll));
        card.add(Box.createVerticalStrut(14));
        card.add(btnConfirm);
        return card;
    }

    private JPanel createMonthlySchedulesListCard() {
        RoundedPanel card = new RoundedPanel(14, CARD_BG, BORDER_GRAY);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(14, 16, 14, 16));

        lblMonthlyListTitle = new JLabel("Lịch họp đã lên trong tháng (0)");
        lblMonthlyListTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblMonthlyListTitle.setForeground(TEXT_DARK);

        monthlyListContainer = new JPanel();
        monthlyListContainer.setLayout(new BoxLayout(monthlyListContainer, BoxLayout.Y_AXIS));
        monthlyListContainer.setOpaque(false);

        JScrollPane scroll = new JScrollPane(monthlyListContainer);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(CARD_BG);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        card.add(lblMonthlyListTitle, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private void renderMonthlyScheduleList() {
        monthlyListContainer.removeAll();
        List<ScheduleItem> monthItems = new ArrayList<>();
        for (Map.Entry<LocalDate, List<ScheduleItem>> entry : scheduleMap.entrySet()) {
            if (YearMonth.from(entry.getKey()).equals(currentYearMonth)) {
                monthItems.addAll(entry.getValue());
            }
        }
        monthItems.sort(Comparator.comparing((ScheduleItem s) -> s.date).thenComparing(s -> s.startTime));
        lblMonthlyListTitle.setText("Lịch họp đã lên trong tháng (" + monthItems.size() + ")");

        if (monthItems.isEmpty()) {
            JLabel lblEmpty = new JLabel("Chưa có lịch họp nào trong tháng này");
            lblEmpty.setFont(new Font("Segoe UI", Font.ITALIC, 12));
            lblEmpty.setForeground(TEXT_MUTED);
            monthlyListContainer.add(lblEmpty);
        } else {
            for (ScheduleItem item : monthItems) {
                RoundedPanel itemCard = new RoundedPanel(10, SCHEDULED_BG, SCHEDULED_BORDER);
                itemCard.setLayout(new BorderLayout(8, 0));
                itemCard.setBorder(new EmptyBorder(9, 12, 9, 12));
                itemCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));

                JPanel leftText = new JPanel();
                leftText.setLayout(new BoxLayout(leftText, BoxLayout.Y_AXIS));
                leftText.setOpaque(false);

                JLabel lblTitle = new JLabel(item.title);
                lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 12));
                lblTitle.setForeground(TEXT_DARK);

                JLabel lblSub = new JLabel(item.format);
                lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                lblSub.setForeground(SCHEDULED_TEXT);

                leftText.add(lblTitle);
                leftText.add(Box.createVerticalStrut(2));
                leftText.add(lblSub);

                String dateShort = item.date.format(DateTimeFormatter.ofPattern("dd/MM"));
                JLabel lblRightTime = new JLabel("<html><div style='text-align:right;'>" + dateShort + "<br>" + item.startTime + "</div></html>");
                lblRightTime.setFont(new Font("Consolas", Font.BOLD, 11));
                lblRightTime.setForeground(SCHEDULED_TEXT);

                itemCard.add(leftText, BorderLayout.CENTER);
                itemCard.add(lblRightTime, BorderLayout.EAST);

                monthlyListContainer.add(itemCard);
                monthlyListContainer.add(Box.createVerticalStrut(8));
            }
        }

        monthlyListContainer.revalidate();
        monthlyListContainer.repaint();
    }

    private void submitNewSchedule() {
        String title = txtMeetingTitle.getText().trim();
        String startTime = txtStartTime.getText().trim();
        String format = cboFormat.getSelectedItem() != null ? cboFormat.getSelectedItem().toString() : "Trực tuyến (UDP)";
        String agenda = txtAgenda.getText().trim();

        if (title.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng nhập tiêu đề cuộc họp!", "Thiếu thông tin", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (startTime.isEmpty()) startTime = "20:00";

        String isoDate = selectedDate.format(DateTimeFormatter.ISO_LOCAL_DATE);
        ClientSocketManager.getInstance().sendRequest(
                PacketProtocol.build(PacketProtocol.CREATE_SCHEDULE, isoDate, startTime, format, title, agenda)
        );

        txtMeetingTitle.setText("");
        txtAgenda.setText("");
    }

    // Nhận danh sách lịch họp tháng từ Server
    public void updateSchedulesFromServer(String rowsData) {
        SwingUtilities.invokeLater(() -> {
            scheduleMap.clear();
            if (rowsData != null && !rowsData.isEmpty()) {
                String[] rows = rowsData.split(Pattern.quote(PacketProtocol.ROW_SEP));
                for (String r : rows) {
                    if (r.isEmpty()) continue;
                    String[] c = r.split(Pattern.quote(PacketProtocol.COL_SEP), -1);
                    if (c.length < 6) continue;
                    LocalDate date = LocalDate.parse(c[1]);
                    ScheduleItem item = new ScheduleItem(date, c[2], c[3], c[4], c[5]);
                    scheduleMap.computeIfAbsent(date, k -> new ArrayList<>()).add(item);
                }
            }
            renderCalendarGrid();
            renderMonthlyScheduleList();
        });
    }

    private JTextField createStyledTextField(String initial) {
        JTextField tf = new JTextField(initial);
        tf.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tf.setPreferredSize(new Dimension(0, 34));
        tf.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY, 1, true),
                new EmptyBorder(5, 10, 5, 10)
        ));
        return tf;
    }

    private JPanel wrapField(String label, JComponent field) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lbl.setForeground(TEXT_MUTED);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(lbl);
        p.add(Box.createVerticalStrut(4));
        p.add(field);
        return p;
    }

    private String formatMainHeader(YearMonth ym) {
        return String.format("Lịch họp Tổ dân phố — Tháng %02d / %d", ym.getMonthValue(), ym.getYear());
    }

    private static class ScheduleItem {
        final LocalDate date;
        final String startTime;
        final String format;
        final String title;
        final String agenda;

        ScheduleItem(LocalDate date, String startTime, String format, String title, String agenda) {
            this.date = date;
            this.startTime = startTime;
            this.format = format;
            this.title = title;
            this.agenda = agenda;
        }
    }

    private static class RoundedPanel extends JPanel {
        private final int radius;
        private final Color bgColor;
        private final Color borderColor;

        RoundedPanel(int radius, Color bgColor, Color borderColor) {
            this.radius = radius;
            this.bgColor = bgColor;
            this.borderColor = borderColor;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Shape round = new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            if (bgColor != null) {
                g2.setColor(bgColor);
                g2.fill(round);
            }
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.draw(round);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}