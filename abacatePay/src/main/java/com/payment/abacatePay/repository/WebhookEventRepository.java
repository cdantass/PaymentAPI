package com.payment.abacatePay.repository;

import com.payment.abacatePay.entity.WebhookEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WebhookEventRepository
        extends JpaRepository<WebhookEvent, String> {

}