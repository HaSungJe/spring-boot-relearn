package com.example.board.member.application.port.in;

public record LoginCommand(String email, String rawPassword) {
}
