package com.example.acldemo.dto;

/**
 * permission must be one of: READ, WRITE, DELETE, ADMINISTRATION
 */
public record ShareRequest(String username, String permission) {
}
