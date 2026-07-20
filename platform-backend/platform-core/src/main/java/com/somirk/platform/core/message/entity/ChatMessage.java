package com.somirk.platform.core.message.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.Table;

import java.time.Instant;
import java.util.UUID;

@Table("chat_message")
public class ChatMessage {
    @Id
    private UUID id;
    private UUID senderId;
    private UUID receiverId;
    private String content;
    private int msgType;
    private Instant sendTime;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getSenderId() { return senderId; }
    public void setSenderId(UUID senderId) { this.senderId = senderId; }
    public UUID getReceiverId() { return receiverId; }
    public void setReceiverId(UUID receiverId) { this.receiverId = receiverId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public int getMsgType() { return msgType; }
    public void setMsgType(int msgType) { this.msgType = msgType; }
    public Instant getSendTime() { return sendTime; }
    public void setSendTime(Instant sendTime) { this.sendTime = sendTime; }
}
