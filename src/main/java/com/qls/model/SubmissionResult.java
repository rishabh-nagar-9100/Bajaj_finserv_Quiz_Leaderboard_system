package com.qls.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public class SubmissionResult {

    @JsonProperty("regNo")
    private String regNo;

    @JsonProperty("totalPollsMade")
    private int totalPollsMade;

    @JsonProperty("submittedTotal")
    private int submittedTotal;

    @JsonProperty("attemptCount")
    private int attemptCount;

    public SubmissionResult() {}

    public SubmissionResult(String regNo, int totalPollsMade, int submittedTotal, int attemptCount) {
        this.regNo = regNo;
        this.totalPollsMade = totalPollsMade;
        this.submittedTotal = submittedTotal;
        this.attemptCount = attemptCount;
    }

    public String getRegNo()          { return regNo; }
    public int getTotalPollsMade()    { return totalPollsMade; }
    public int getSubmittedTotal()    { return submittedTotal; }
    public int getAttemptCount()      { return attemptCount; }

    public void setRegNo(String regNo)                   { this.regNo = regNo; }
    public void setTotalPollsMade(int totalPollsMade)    { this.totalPollsMade = totalPollsMade; }
    public void setSubmittedTotal(int submittedTotal)    { this.submittedTotal = submittedTotal; }
    public void setAttemptCount(int attemptCount)        { this.attemptCount = attemptCount; }

    @Override
    public String toString() {
        return String.format(
                "SubmissionResult{regNo='%s', totalPollsMade=%d, submittedTotal=%d, attemptCount=%d}",
                regNo, totalPollsMade, submittedTotal, attemptCount);
    }
}
