package com.somirk.platform.core.integration.payment.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.Table;
import com.somirk.platform.core.identity.support.UuidTypeHandler;

import java.time.Instant;
import java.util.UUID;

@Table("sys_pay_order")
public class SysPayOrder {
    @Id
    @Column(typeHandler = UuidTypeHandler.class)
    private UUID id;
    private String orderNo;
    private String channel;
    private int amountFen;
    private String subject;
    private String status;
    private String providerTradeNo;
    private String notifyRaw;
    private Instant createdAt;
    private Instant paidAt;
    private Instant refundAt;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getOrderNo() {
        return orderNo;
    }

    public void setOrderNo(String orderNo) {
        this.orderNo = orderNo;
    }

    public String getChannel() {
        return channel;
    }

    public void setChannel(String channel) {
        this.channel = channel;
    }

    public int getAmountFen() {
        return amountFen;
    }

    public void setAmountFen(int amountFen) {
        this.amountFen = amountFen;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getProviderTradeNo() {
        return providerTradeNo;
    }

    public void setProviderTradeNo(String providerTradeNo) {
        this.providerTradeNo = providerTradeNo;
    }

    public String getNotifyRaw() {
        return notifyRaw;
    }

    public void setNotifyRaw(String notifyRaw) {
        this.notifyRaw = notifyRaw;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(Instant paidAt) {
        this.paidAt = paidAt;
    }

    public Instant getRefundAt() {
        return refundAt;
    }

    public void setRefundAt(Instant refundAt) {
        this.refundAt = refundAt;
    }
}
