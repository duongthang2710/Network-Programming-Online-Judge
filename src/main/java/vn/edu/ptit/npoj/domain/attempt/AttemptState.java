package vn.edu.ptit.npoj.domain.attempt;

public enum AttemptState {
    CREATED,
    TOKEN_ISSUED,
    CLIENT_IDENTIFIED,
    INPUT_GENERATED,
    INPUT_SENT,
    AWAITING_ANSWER,
    RECEIVED,
    VALIDATING,
    CLOSED
}

