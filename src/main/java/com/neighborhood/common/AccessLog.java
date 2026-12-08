package com.neighborhood.common;

public class AccessLog {
    private int logId;
    private int userId;
    private String username;
    private String ipAddress;
    private int clientPort;
    private String loginTime;
    private String logoutTime;

    public AccessLog(int logId, int userId, String username, String ipAddress, int clientPort, String loginTime, String logoutTime) {
        this.logId = logId;
        this.userId = userId;
        this.username = username;
        this.ipAddress = ipAddress;
        this.clientPort = clientPort;
        this.loginTime = loginTime;
        this.logoutTime = logoutTime;
    }

    public int getLogId() { return logId; }
    public int getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getIpAddress() { return ipAddress; }
    public int getClientPort() { return clientPort; }
    public String getLoginTime() { return loginTime; }
    public String getLogoutTime() { return logoutTime; }
}