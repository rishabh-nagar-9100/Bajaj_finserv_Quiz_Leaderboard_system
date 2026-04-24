package com.qls.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Objects;

@JsonIgnoreProperties(ignoreUnknown = true)
public class QuizEvent {

    @JsonProperty("roundId")
    private String roundId;

    @JsonProperty("participant")
    private String participant;

    @JsonProperty("score")
    private int score;

    public QuizEvent() {}

    public QuizEvent(String roundId, String participant, int score) {
        this.roundId = roundId;
        this.participant = participant;
        this.score = score;
    }

    public String deduplicationKey() {
        return roundId + "|" + participant;
    }

    public String getRoundId()     { return roundId; }
    public String getParticipant() { return participant; }
    public int    getScore()       { return score; }

    public void setRoundId(String roundId)         { this.roundId = roundId; }
    public void setParticipant(String participant)  { this.participant = participant; }
    public void setScore(int score)                { this.score = score; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        QuizEvent that = (QuizEvent) o;
        return score == that.score &&
               Objects.equals(roundId, that.roundId) &&
               Objects.equals(participant, that.participant);
    }

    @Override
    public int hashCode() {
        return Objects.hash(roundId, participant, score);
    }

    @Override
    public String toString() {
        return String.format("QuizEvent{round=%s, participant=%s, score=%d}", roundId, participant, score);
    }
}
