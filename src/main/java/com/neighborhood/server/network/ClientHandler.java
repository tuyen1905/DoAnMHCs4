package com.neighborhood.server.network;

import com.neighborhood.common.*;
import com.neighborhood.server.dao.*;
import java.io.*;
import java.net.Socket;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

public class ClientHandler extends Thread {
    private final Socket socket;
    private final MultiThreadTCPServer server;
    private BufferedReader streamIn;
    private PrintWriter streamOut;

    private User currentUser;
    private int currentLogId = -1;
    private volatile boolean connected = true;

    private final UserDAO userDAO = new UserDAO();
    private final CitizenDAO citizenDAO = new CitizenDAO();
    private final AccessLogDAO logDAO = new AccessLogDAO();
    private final MessageDAO messageDAO = new MessageDAO();
    private final MeetingScheduleDAO scheduleDAO = new MeetingScheduleDAO();
    private final CommunityFeatureDAO featureDAO = new CommunityFeatureDAO();

    public ClientHandler(Socket socket, MultiThreadTCPServer server) {
        this.socket = socket;
        this.server = server;
        try {
            this.streamIn = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
            this.streamOut = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public User getCurrentUser() { return currentUser; }
    public String getClientIp() { return socket.getInetAddress().getHostAddress(); }
    public int getClientPort() { return socket.getPort(); }

    public synchronized void sendMessage(String message) {
        if (streamOut != null && !socket.isClosed()) {
            streamOut.println(message);
        }
    }

    @Override
    public void run() {
        try {
            String rawLine;
            while (connected && (rawLine = streamIn.readLine()) != null) {
                handleCommand(rawLine);
            }
        } catch (IOException e) {
            // Client ngắt kết nối đột ngột
        } finally {
            closeConnection();
        }
    }

    private void handleCommand(String raw) {
        String[] parts = PacketProtocol.parse(raw);
        if (parts.length == 0) return;
        String cmd = parts[0];

        switch (cmd) {
            case PacketProtocol.LOGIN -> {
                String username = parts[1];
                String password = parts[2];
                User user = userDAO.login(username, password);
                if (user == null) {
                    sendMessage(PacketProtocol.build(PacketProtocol.LOGIN_ERR, "Sai tên đăng nhập hoặc mật khẩu!"));
                } else if (user.isBanned()) {
                    sendMessage(PacketProtocol.build(PacketProtocol.LOGIN_ERR, "Tài khoản của bạn đã bị khóa bởi Quản trị viên!"));
                } else if (server.isUserOnline(username)) {
                    sendMessage(PacketProtocol.build(PacketProtocol.LOGIN_ERR, "Tài khoản này đang đăng nhập ở thiết bị khác!"));
                } else {
                    this.currentUser = user;
                    this.currentLogId = logDAO.recordLogin(user.getUserId(), getClientIp(), getClientPort());
                    server.registerOnlineClient(username, this);
                    sendMessage(PacketProtocol.build(
                            PacketProtocol.LOGIN_OK,
                            String.valueOf(user.getUserId()),
                            user.getRole(),
                            user.getHouseholdId() != null ? user.getHouseholdId() : ""
                    ));
                    server.broadcastOnlineList();
                }
            }

            case PacketProtocol.REGISTER -> {
                String res = userDAO.register(parts[1], parts[2], parts[3]);
                if ("OK".equals(res)) {
                    sendMessage(PacketProtocol.build(PacketProtocol.REGISTER_OK, "Đăng ký tài khoản thành công!"));
                } else {
                    sendMessage(PacketProtocol.build(PacketProtocol.REGISTER_ERR, res));
                }
            }

            case PacketProtocol.GET_FAMILY -> {
                String householdId = parts[1];
                List<Citizen> list = citizenDAO.getByHouseholdId(householdId);
                sendMessage(PacketProtocol.build(PacketProtocol.DATA_RES, "FAMILY_MEMBERS", serializeCitizens(list)));
            }

            case PacketProtocol.GET_SCHEDULES -> {
                int year = Integer.parseInt(parts[1]);
                int month = Integer.parseInt(parts[2]);
                String rows = scheduleDAO.getSchedulesByMonth(year, month);
                sendMessage(PacketProtocol.build(PacketProtocol.SCHEDULES_RES, rows));
            }

            case PacketProtocol.CREATE_SCHEDULE -> {
                String creator = currentUser.getUsername();
                String dateStr = parts[1]; // yyyy-MM-dd
                String startTime = parts[2];
                String format = parts[3];
                String title = parts[4];
                String agenda = parts.length > 5 ? parts[5] : "";

                boolean ok = scheduleDAO.insertSchedule(dateStr, startTime, format, title, agenda, creator);
                if (ok) {
                    // Tự động gửi thông báo vào nhóm chung Tổ dân phố cho bà con nắm lịch
                    String notifyMsg = " THÔNG BÁO LỊCH HỌP MỚI: \"" + title + "\" vào lúc " + startTime + " ngày " + dateStr + " (" + format + ").";
                    String nowTime = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
                    messageDAO.saveRichMessage(creator, null, "GROUP", notifyMsg, null, null, nowTime);
                    server.broadcastAll(PacketProtocol.build(PacketProtocol.CHAT_GROUP, creator, nowTime, notifyMsg));

                    String[] ymd = dateStr.split("-");
                    String updatedRows = scheduleDAO.getSchedulesByMonth(Integer.parseInt(ymd[0]), Integer.parseInt(ymd[1]));
                    server.broadcastAll(PacketProtocol.build(PacketProtocol.SCHEDULES_RES, updatedRows));
                }
                sendMessage(PacketProtocol.build(PacketProtocol.ACTION_RES, ok ? "OK" : "ERR",
                        ok ? "Đã lên lịch họp và gửi thông báo tới toàn tổ dân phố!" : "Lỗi lưu lịch họp!"));
            }

            case PacketProtocol.FILTER_DATA -> {
                String type = parts[1];
                if ("ALL_HOUSEHOLDS".equals(type)) {
                    HouseholdDAO hDao = new HouseholdDAO();
                    List<Household> houses = hDao.getAllHouseholds();
                    String serialized = houses.stream()
                            .map(h -> {
                                int count = citizenDAO.getByHouseholdId(h.getHouseholdId()).size();
                                return String.join(PacketProtocol.COL_SEP,
                                        h.getHouseholdId(), h.getHeadName(), h.getAddress(), h.getEconomicStatus(), String.valueOf(count));
                            })
                            .collect(Collectors.joining(PacketProtocol.ROW_SEP));
                    sendMessage(PacketProtocol.build(PacketProtocol.DATA_RES, "ALL_HOUSEHOLDS", serialized));
                } else if ("POOR".equals(type)) {
                    List<Household> houses = citizenDAO.filterPoorHouseholds();
                    String serialized = houses.stream()
                            .map(h -> {
                                int count = citizenDAO.getByHouseholdId(h.getHouseholdId()).size();
                                return String.join(PacketProtocol.COL_SEP,
                                        h.getHouseholdId(), h.getHeadName(), h.getAddress(), h.getEconomicStatus(), String.valueOf(count));
                            })
                            .collect(Collectors.joining(PacketProtocol.ROW_SEP));
                    sendMessage(PacketProtocol.build(PacketProtocol.DATA_RES, "POOR_HOUSEHOLDS", serialized));
                } else if ("NVQS".equals(type)) {
                    List<Citizen> list = citizenDAO.filterMilitaryService();
                    sendMessage(PacketProtocol.build(PacketProtocol.DATA_RES, "NVQS_CITIZENS", serializeCitizens(list)));
                } else if ("RETIRE".equals(type)) {
                    List<Citizen> list = citizenDAO.filterRetirementAge();
                    sendMessage(PacketProtocol.build(PacketProtocol.DATA_RES, "RETIRE_CITIZENS", serializeCitizens(list)));
                } else {
                    List<Citizen> list = citizenDAO.getAllCitizens();
                    sendMessage(PacketProtocol.build(PacketProtocol.DATA_RES, "ALL_CITIZENS", serializeCitizens(list)));
                }
            }

            case PacketProtocol.SAVE_CITIZEN -> {
                Citizen c = new Citizen(parts[2], parts[3], parts[4], parts[5], parts[6], parts[7], parts[8], parts[9]);
                boolean ok = citizenDAO.saveOrUpdateCitizen(parts[1], c);
                sendMessage(PacketProtocol.build(PacketProtocol.ACTION_RES, ok ? "OK" : "ERR",
                        ok ? "Lưu thông tin nhân khẩu thành công!" : "Lỗi lưu dữ liệu (Kiểm tra trùng CCCD hoặc định dạng ngày)!"));
            }

            case PacketProtocol.CHAT_PRIVATE -> {
                String sender = currentUser.getUsername();
                String receiver = parts[1];
                String text = parts[2];
                String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
                // Luôn lưu DB trước để người nhận offline vẫn thấy khi đăng nhập lại
                messageDAO.saveRichMessage(sender, receiver, "PRIVATE", text, null, null, time);
                server.sendPrivateMessage(sender, receiver, PacketProtocol.build(PacketProtocol.CHAT_PRIVATE, sender, time, text));
            }

            case PacketProtocol.CHAT_GROUP -> {
                String sender = currentUser.getUsername();
                String text = parts[1];
                String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
                messageDAO.saveRichMessage(sender, null, "GROUP", text, null, null, time);
                server.broadcastAll(PacketProtocol.build(PacketProtocol.CHAT_GROUP, sender, time, text));
            }

            case PacketProtocol.VOICE_MSG -> {
                String sender = currentUser.getUsername();
                String targetType = parts[1];
                String receiver = parts[2];
                String base64Audio = parts[3];
                String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
                messageDAO.saveRichMessage(sender, "GROUP".equals(targetType) ? null : receiver, "VOICE", "[Tin nhắn thoại]", null, base64Audio, time);

                String packet = PacketProtocol.build(PacketProtocol.VOICE_MSG, targetType, sender, time, base64Audio);
                if ("GROUP".equals(targetType)) {
                    server.broadcastAll(packet);
                } else {
                    server.sendPrivateMessage(sender, receiver, packet);
                }
            }

            case PacketProtocol.FILE_MSG -> {
                String sender = currentUser.getUsername();
                String targetType = parts[1];
                String receiver = parts[2];
                String fileType = parts[3];
                String fileName = parts[4];
                String base64Data = parts[5];
                String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));

                messageDAO.saveRichMessage(sender, "GROUP".equals(targetType) ? null : receiver, fileType, fileName, fileName, base64Data, time);

                String packet = PacketProtocol.build(PacketProtocol.FILE_MSG, targetType, sender, time, fileType, fileName, base64Data);
                if ("GROUP".equals(targetType)) {
                    server.broadcastAll(packet);
                } else {
                    server.sendPrivateMessage(sender, receiver, packet);
                }
            }

            case PacketProtocol.GET_HISTORY -> {
                String me = currentUser.getUsername();
                String targetType = parts[1];
                String targetId = parts[2];
                int offset = Integer.parseInt(parts[3]);
                int limit = Integer.parseInt(parts[4]);

                String[] res = messageDAO.getHistoryPage(me, targetType, targetId, offset, limit);
                String channelKey = "GROUP".equals(targetType) ? "GROUP_ALL" : targetId;
                sendMessage(PacketProtocol.build(PacketProtocol.HISTORY_RES, channelKey, res[0], res[1]));
            }

            case PacketProtocol.GET_RECENT_CHATS -> {
                String me = currentUser.getUsername();
                String recentRows = messageDAO.getRecentConversations(me);
                sendMessage(PacketProtocol.build(PacketProtocol.RECENT_CHATS_RES, recentRows));
            }

            case PacketProtocol.SEARCH_USERS -> {
                String me = currentUser.getUsername();
                String keyword = parts.length > 1 ? parts[1].trim() : "";
                String foundRows = keyword.isEmpty() ? "" : userDAO.searchUsersByKeyword(keyword, me);
                sendMessage(PacketProtocol.build(PacketProtocol.SEARCH_USERS_RES, foundRows));
            }

            case PacketProtocol.START_MEETING -> {
                String host = currentUser.getUsername();
                String roomName = (parts.length > 1 && !parts[1].trim().isEmpty())
                        ? parts[1].trim()
                        : ("Phòng họp Tổ dân phố — " + host);
                int roomId = scheduleDAO.createRoom(roomName, host);
                server.broadcastAll(PacketProtocol.build(PacketProtocol.START_MEETING, host, roomName, String.valueOf(roomId)));
                server.broadcastAll(PacketProtocol.build(PacketProtocol.MEETINGS_RES, scheduleDAO.getAllRooms()));
            }

            case PacketProtocol.END_MEETING -> {
                if (parts.length > 1) {
                    int roomId = Integer.parseInt(parts[1]);
                    scheduleDAO.endRoom(roomId);
                    server.broadcastAll(PacketProtocol.build(PacketProtocol.END_MEETING, String.valueOf(roomId)));
                    server.broadcastAll(PacketProtocol.build(PacketProtocol.MEETINGS_RES, scheduleDAO.getAllRooms()));
                }
            }

            case PacketProtocol.GET_MEETINGS -> {
                sendMessage(PacketProtocol.build(PacketProtocol.MEETINGS_RES, scheduleDAO.getAllRooms()));
            }

            case PacketProtocol.GET_ALL_SCHEDULES -> {
                sendMessage(PacketProtocol.build(PacketProtocol.SCHEDULES_RES, scheduleDAO.getAllSchedules()));
            }

            case PacketProtocol.LEAVE_MEETING -> {
                if (currentUser != null) {
                    server.getUdpRelay().removeParticipant(currentUser.getUsername());
                }
            }

            // --- 1. TẠM TRÚ / TẠM VẮNG ---
            case PacketProtocol.SUBMIT_RESIDENCE -> {
                String hkId     = parts.length > 1 ? parts[1] : "";
                String regType  = parts.length > 2 ? parts[2] : "TAM_TRU";
                String fullName = parts.length > 3 ? parts[3] : "";
                String cccd     = parts.length > 4 ? parts[4] : "";
                String dob      = parts.length > 5 ? parts[5] : "";
                String fromDate = parts.length > 6 ? parts[6] : "";
                String toDate   = parts.length > 7 ? parts[7] : "";
                String addr     = parts.length > 8 ? parts[8] : "";
                String reason   = parts.length > 9 ? parts[9] : "";

                if (fullName.trim().isEmpty() || cccd.trim().isEmpty()) {
                    sendMessage(PacketProtocol.build(PacketProtocol.ACTION_RES, "ERR",
                            "Vui lòng nhập đầy đủ Họ tên và số CCCD!"));
                    break;
                }

                boolean ok = featureDAO.submitResidence(hkId, regType, fullName, cccd, dob, fromDate, toDate, addr, reason);
                sendMessage(PacketProtocol.build(PacketProtocol.ACTION_RES, ok ? "OK" : "ERR",
                        ok ? "Đã gửi tờ khai Tạm trú/Tạm vắng tới Tổ trưởng chờ phê duyệt!"
                                : "Lỗi lưu tờ khai (Kiểm tra lại Mã hộ khẩu hoặc kết nối CSDL)!"));
                if (ok) {
                    server.broadcastAll(PacketProtocol.build(PacketProtocol.RESIDENCES_RES, featureDAO.getResidences("")));
                }
            }

            case PacketProtocol.GET_RESIDENCES -> {
                String hkFilter = parts.length > 1 ? parts[1] : "";
                sendMessage(PacketProtocol.build(PacketProtocol.RESIDENCES_RES, featureDAO.getResidences(hkFilter)));
            }

            case PacketProtocol.REVIEW_RESIDENCE -> {
                if (parts.length >= 4) {
                    int regId = Integer.parseInt(parts[1]);
                    boolean ok = featureDAO.reviewResidence(regId, parts[2], parts[3]);
                    sendMessage(PacketProtocol.build(PacketProtocol.ACTION_RES, ok ? "OK" : "ERR",
                            ok ? "Đã cập nhật trạng thái duyệt hồ sơ!" : "Lỗi duyệt hồ sơ!"));
                    if (ok) {
                        server.broadcastAll(PacketProtocol.build(PacketProtocol.RESIDENCES_RES, featureDAO.getResidences("")));
                    }
                }
            }

            // --- 2. GHIM TIN NHẮN QUAN TRỌNG ---
            case PacketProtocol.PIN_MESSAGE -> {
                if (parts.length >= 2) {
                    featureDAO.pinMessage(currentUser.getUsername(), parts[1]);
                    String[] pin = featureDAO.getPinnedMessage();
                    server.broadcastAll(PacketProtocol.build(PacketProtocol.PINNED_RES, pin[0], pin[1], pin[2]));
                }
            }

            case PacketProtocol.UNPIN_MESSAGE -> {
                featureDAO.unpinMessage();
                server.broadcastAll(PacketProtocol.build(PacketProtocol.PINNED_RES, "", "", ""));
            }

            case PacketProtocol.GET_PINNED -> {
                String[] pin = featureDAO.getPinnedMessage();
                sendMessage(PacketProtocol.build(PacketProtocol.PINNED_RES, pin[0], pin[1], pin[2]));
            }

            // --- 3. KHẢO SÁT Ý KIẾN ---
            case PacketProtocol.CREATE_POLL -> {
                if (parts.length >= 3) {
                    String[] opts = parts[2].split(";;");
                    boolean ok = featureDAO.createPoll(parts[1], currentUser.getUsername(), opts);
                    sendMessage(PacketProtocol.build(PacketProtocol.ACTION_RES, ok ? "OK" : "ERR",
                            ok ? "Đã phát hành khảo sát ý kiến tới toàn Tổ dân phố!" : "Không thể tạo khảo sát!"));
                    if (ok) {
                        server.broadcastAll(PacketProtocol.build(PacketProtocol.POLLS_RES, featureDAO.getAllPolls(currentUser.getUsername())));
                    }
                }
            }

            case PacketProtocol.VOTE_POLL -> {
                if (parts.length >= 3) {
                    int pollId = Integer.parseInt(parts[1]);
                    int optionId = Integer.parseInt(parts[2]);
                    featureDAO.votePoll(pollId, optionId, currentUser.getUsername());
                    sendMessage(PacketProtocol.build(PacketProtocol.POLLS_RES, featureDAO.getAllPolls(currentUser.getUsername())));
                }
            }

            case PacketProtocol.CLOSE_POLL -> {
                if (parts.length >= 2) {
                    featureDAO.closePoll(Integer.parseInt(parts[1]));
                    server.broadcastAll(PacketProtocol.build(PacketProtocol.POLLS_RES, featureDAO.getAllPolls(currentUser.getUsername())));
                }
            }

            case PacketProtocol.GET_POLLS -> {
                sendMessage(PacketProtocol.build(PacketProtocol.POLLS_RES, featureDAO.getAllPolls(currentUser.getUsername())));
            }
        }
    }

    private String serializeCitizens(List<Citizen> list) {
        return list.stream()
                .map(c -> String.join(PacketProtocol.COL_SEP,
                        c.getCitizenId(), c.getHouseholdId(), c.getFullName(), c.getDob(),
                        String.valueOf(c.getAge()), c.getGender(), c.getRelationship(),
                        c.getEducationLevel() != null ? c.getEducationLevel() : "",
                        c.getOccupation() != null ? c.getOccupation() : ""))
                .collect(Collectors.joining(PacketProtocol.ROW_SEP));
    }

    public void forceBanDisconnect() {
        sendMessage(PacketProtocol.build(PacketProtocol.FORCE_BAN, "Tài khoản của bạn vừa bị Quản trị viên khóa!"));
        closeConnection();
    }

    public synchronized void closeConnection() {
        if (!connected) return;
        connected = false;
        if (currentUser != null) {
            logDAO.recordLogout(currentLogId);
            server.removeOnlineClient(currentUser.getUsername());
            server.getUdpRelay().removeParticipant(currentUser.getUsername());
            server.broadcastOnlineList();
            currentUser = null;
        }
        try {
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException ignored) {}
    }
}