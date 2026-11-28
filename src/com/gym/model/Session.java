package com.gym.model;

public class Session {
    private final String sessionId;
    private final Member member;
    private final Trainer trainer;
    private final String slot;
    private SessionStatus status;

    public Session(String sessionId, Member member, Trainer trainer, String slot) {
        this.sessionId = sessionId;
        this.member = member;
        this.trainer = trainer;
        this.slot = slot;
        this.status = SessionStatus.REQUESTED;
    }

    public void confirm() { this.status = SessionStatus.CONFIRMED; }
    public void cancel() { this.status = SessionStatus.CANCELLED; }

    public String getSessionId() { return sessionId; }
    public Member getMember() { return member; }
    public Trainer getTrainer() { return trainer; }
    public String getSlot() { return slot; }
    public SessionStatus getStatus() { return status; }

    @Override
    public String toString() {
        return slot + " | " + member.getName() + " with " + trainer.getName() + " [" + status + "]";
    }
}
