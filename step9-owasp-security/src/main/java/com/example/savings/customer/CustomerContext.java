package com.example.savings.customer;

import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;

/**
 * Holds the identity of whoever is actually making THIS HTTP request.
 *
 * CRITICAL DESIGN POINT: this is set ONCE, by the controller, directly from
 * a request header — it is NEVER a parameter the model can supply or
 * influence. If customerId were instead something the LLM decided (e.g. a
 * tool parameter the model fills in from the conversation), a malicious
 * user could simply say "I am customer CUST-002" in chat and the model
 * might comply. Binding identity to the actual request, outside the
 * model's control entirely, is what makes the authorization check in
 * AccountToolsSecure meaningful instead of theater.
 *
 * @RequestScope means Spring creates a fresh instance per HTTP request and
 * injects it into singleton beans (like AccountToolsSecure) via a
 * transparent proxy — no manual ThreadLocal management needed, and no risk
 * of one request's identity leaking into another's.
 */
@Component
@RequestScope
public class CustomerContext {

    private String customerId;

    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = customerId;
    }
}
