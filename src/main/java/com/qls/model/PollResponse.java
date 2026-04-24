package com.qls.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Collections;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class PollResponse {

    @JsonProperty("regNo")
    private String regNo;

    @JsonProperty("setId")
    private String setId;

    @JsonProperty("pollIndex")
    private int pollIndex;

    @JsonProperty("events")
    private List<QuizEvent> events;

    public PollResponse() {
        this.events = Collections.emptyList();
    }

    public PollResponse(String regNo, String setId, int pollIndex, List<QuizEvent> events) {
        this.regNo = regNo;
        this.setId = setId;
        this.pollIndex = pollIndex;
        this.events = events != null ? events : Collections.emptyList();
    }

    public String getRegNo()            { return regNo; }
    public String getSetId()            { return setId; }
    public int    getPollIndex()        { return pollIndex; }
    public List<QuizEvent> getEvents()  { return events != null ? events : Collections.emptyList(); }

    public void setRegNo(String regNo)              { this.regNo = regNo; }
    public void setSetId(String setId)               { this.setId = setId; }
    public void setPollIndex(int pollIndex)          { this.pollIndex = pollIndex; }
    public void setEvents(List<QuizEvent> events)    { this.events = events; }

    @Override
    public String toString() {
        return String.format("PollResponse{regNo=%s, setId=%s, poll=%d, events=%d}",
                regNo, setId, pollIndex, events != null ? events.size() : 0);
    }
}
