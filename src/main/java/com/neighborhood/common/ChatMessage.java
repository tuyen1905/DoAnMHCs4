package com.neighborhood.common;

public class ChatMessage {
    private int msgId;
    private int senderId;
    private String senderName;
    private int receiverId;
    private String msgType; // "PRIVATE", "GROUP", "VOICE"
    private String content;
    private String sentAt;

    public ChatMessage() {}

    public ChatMessage(String senderName, String msgType, String content, String sentAt) {
        this.senderName = senderName;
        this.msgType = msgType;
        this.content = content;
        this.sentAt = sentAt;
    }

    public int getMsgId() { return msgId; }
    public void setMsgId(int msgId) { this.msgId = msgId; }
    public int getSenderId() { return senderId; }
    public void setSenderId(int senderId) { this.senderId = senderId; }
    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }
    public int getReceiverId() { return receiverId; }
    public void setReceiverId(int receiverId) { this.receiverId = receiverId; }
    public String getMsgType() { return msgType; }
    public void setMsgType(String msgType) { this.msgType = msgType; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getSentAt() { return sentAt; }
    public void setSentAt(String sentAt) { this.sentAt = sentAt; }
}