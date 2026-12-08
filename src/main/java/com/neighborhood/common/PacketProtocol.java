package com.neighborhood.common;

import java.util.regex.Pattern;

public class PacketProtocol {
    // Dùng ký tự điều khiển không in được để không bao giờ xung đột với nội dung chat (|, ;, ~) hoặc Base64
    public static final String SEP = "\u001F";
    public static final String ROW_SEP = "\u001E";
    public static final String COL_SEP = "\u001D";

    // Các mã lệnh xác thực & quản trị
    public static final String LOGIN = "LOGIN";
    public static final String LOGIN_OK = "LOGIN_OK";
    public static final String LOGIN_ERR = "LOGIN_ERR";
    public static final String REGISTER = "REGISTER";
    public static final String REGISTER_OK = "REGISTER_OK";
    public static final String REGISTER_ERR = "REGISTER_ERR";
    public static final String FORCE_BAN = "FORCE_BAN";

    // Các mã lệnh nghiệp vụ Hộ khẩu & Thống kê
    public static final String GET_FAMILY = "GET_FAMILY";
    public static final String SAVE_CITIZEN = "SAVE_CITIZEN";
    public static final String FILTER_DATA = "FILTER_DATA";
    public static final String DATA_RES = "DATA_RES";
    public static final String ACTION_RES = "ACTION_RES";

    // Các mã lệnh Giao tiếp cộng đồng (Chat, Voice, File, Lịch sử, Tìm kiếm)
    public static final String ONLINE_LIST = "ONLINE_LIST";
    public static final String CHAT_PRIVATE = "CHAT_PRIVATE";
    public static final String CHAT_GROUP = "CHAT_GROUP";
    public static final String VOICE_MSG = "VOICE_MSG";
    public static final String FILE_MSG = "FILE_MSG";               // FILE_MSG|targetType|receiver|fileType|fileName|base64Data
    public static final String GET_HISTORY = "GET_HISTORY";         // GET_HISTORY|targetType|targetId|offset|limit
    public static final String HISTORY_RES = "HISTORY_RES";         // HISTORY_RES|channelKey|hasMore|rows
    public static final String GET_RECENT_CHATS = "GET_RECENT_CHATS"; // GET_RECENT_CHATS
    public static final String RECENT_CHATS_RES = "RECENT_CHATS_RES"; // RECENT_CHATS_RES|rows
    public static final String SEARCH_USERS = "SEARCH_USERS";       // SEARCH_USERS|keyword
    public static final String SEARCH_USERS_RES = "SEARCH_USERS_RES"; // SEARCH_USERS_RES|rows

    // Các mã lệnh Phòng họp trực tuyến
    public static final String START_MEETING = "START_MEETING";
    public static final String JOIN_MEETING = "JOIN_MEETING";
    public static final String LEAVE_MEETING = "LEAVE_MEETING";

    public static final String CREATE_SCHEDULE = "CREATE_SCHEDULE"; // CREATE_SCHEDULE|yyyy-MM-dd|time|format|title|agenda
    public static final String GET_SCHEDULES = "GET_SCHEDULES";     // GET_SCHEDULES|year|month
    public static final String SCHEDULES_RES = "SCHEDULES_RES";     // SCHEDULES_RES|rows

    public static final String END_MEETING = "END_MEETING";         // END_MEETING|roomId
    public static final String GET_MEETINGS = "GET_MEETINGS";       // GET_MEETINGS
    public static final String MEETINGS_RES = "MEETINGS_RES";       // MEETINGS_RES|rows
    public static final String GET_ALL_SCHEDULES = "GET_ALL_SCHEDULES"; // GET_ALL_SCHEDULES
    public static String build(String... parts) {
        return String.join(SEP, parts);
    }

    public static String[] parse(String rawMessage) {
        if (rawMessage == null) return new String[0];
        return rawMessage.split(Pattern.quote(SEP), -1);
    }
}