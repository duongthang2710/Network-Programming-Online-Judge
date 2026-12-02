package vn.edu.ptit.npoj.application.attempt;

public record ExamServerDescriptor(
        String host,
        int port,
        String endpoint,
        boolean external
) { }
