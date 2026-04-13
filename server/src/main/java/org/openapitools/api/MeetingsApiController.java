package org.openapitools.api;

import org.openapitools.model.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.NativeWebRequest;

import javax.annotation.Generated;
import javax.validation.Valid;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Generated(value = "org.openapitools.codegen.languages.SpringCodegen", date = "2025-12-23T11:58:03.349157225+01:00[Europe/Vienna]")
@RestController
@RequestMapping("${openapi.meetingScheduler.base-path:}")
public class MeetingsApiController implements MeetingsApi {

    private final NativeWebRequest request;
    private final Map<String, Meeting> meetings = new ConcurrentHashMap<>();
    private final Map<String, List<Vote>> votes = new ConcurrentHashMap<>();
    private final Map<String, Map<String, MeetingVoteSummary>> voteSummaries = new ConcurrentHashMap<>();

    @Autowired
    public MeetingsApiController(NativeWebRequest request) {
        this.request = request;
    }

    @Override
    public Optional<NativeWebRequest> getRequest() {
        return Optional.ofNullable(request);
    }

    @Override
    public ResponseEntity<Meeting> createMeeting(@Valid @RequestBody MeetingCreate meetingCreate) {
        Meeting meeting = new Meeting();
        meeting.setId(UUID.randomUUID().toString());
        meeting.setTitle(meetingCreate.getTitle());
        meeting.setSlots(new CopyOnWriteArrayList<>());

        meetings.put(meeting.getId(), meeting);
        return new ResponseEntity<>(meeting, HttpStatus.CREATED);
    }

    @Override
    public ResponseEntity<List<Meeting>> listMeetings() {
        return ResponseEntity.ok(new ArrayList<>(meetings.values()));
    }

    @Override
    public ResponseEntity<TimeSlot> addTimeSlot(@PathVariable("meetingId") String meetingId,
                                                @Valid @RequestBody TimeSlotCreate timeSlotCreate) {
        Meeting meeting = meetings.get(meetingId);
        if (meeting == null) {
            return ResponseEntity.notFound().build();
        }

        TimeSlot slot = new TimeSlot();
        slot.setId(UUID.randomUUID().toString());
        slot.setStartTime(timeSlotCreate.getStartTime());
        slot.setEndTime(timeSlotCreate.getEndTime());

        meeting.getSlots().add(slot);
        return new ResponseEntity<>(slot, HttpStatus.CREATED);
    }

    @Override
    public ResponseEntity<Void> removeAllTimeSlots(@PathVariable("meetingId") String meetingId) {
        Meeting meeting = meetings.get(meetingId);
        if (meeting == null) {
            return ResponseEntity.notFound().build();
        }
        meeting.getSlots().clear();
        return ResponseEntity.noContent().build();
    }


  @Override
public ResponseEntity<List<Vote>> submitVote(@PathVariable("meetingId") String meetingId,
                                             @Valid @RequestBody List<@Valid VoteCreate> voteCreate) {
    if (!meetings.containsKey(meetingId)) {
        return ResponseEntity.notFound().build();
    }

    Meeting meeting = meetings.get(meetingId);
    List<Vote> meetingVotes = votes.computeIfAbsent(meetingId, k -> new CopyOnWriteArrayList<>());
    List<Vote> createdVotes = new ArrayList<>();

    for (VoteCreate vc : voteCreate) {
        // Validate that the slot exists in the meeting
        boolean slotExists = meeting.getSlots().stream()
            .anyMatch(slot -> slot.getId().equals(vc.getSlotId()));
        
        if (!slotExists) {
            return ResponseEntity.badRequest().build();
        }

        Vote v = new Vote();
        v.setSlotId(vc.getSlotId());
        v.setUser(vc.getUser());
        v.setAvailability(Vote.AvailabilityEnum.fromValue(vc.getAvailability().getValue()));

        // Check for duplicate votes (same user, same slot) and remove old vote
        meetingVotes.removeIf(existingVote -> 
            existingVote.getUser().equals(v.getUser()) && 
            existingVote.getSlotId().equals(v.getSlotId()));
        
        meetingVotes.add(v);
        createdVotes.add(v);
    }

    return new ResponseEntity<>(createdVotes, HttpStatus.CREATED);
}

    @Override
    public ResponseEntity<MeetingVoteSummary> getMeetingVoteSummary(@PathVariable("meetingId") String meetingId) {
        MeetingVoteSummary summary = new MeetingVoteSummary();
        
        List<Vote> meetingVotes = votes.get(meetingId);
        if (meetingVotes == null || meetingVotes.isEmpty()) {
            summary.setSlotId("aggregated");
            summary.setYesVotes(0);
            summary.setNoVotes(0);
            summary.setMaybeVotes(0);
        } else {
            int yes = 0, no = 0, maybe = 0;
            
            for (Vote v : meetingVotes) {
                if (v.getAvailability() != null) {
                    switch (v.getAvailability()) {
                        case TRUE:
                            yes++;
                            break;
                        case FALSE:
                            no++;
                            break;
                        case MAYBE:
                            maybe++;
                            break;
                    }
                }
            }
            
            summary.setSlotId("aggregated");
            summary.setYesVotes(yes);
            summary.setNoVotes(no);
            summary.setMaybeVotes(maybe);
        }
        
        return ResponseEntity.ok(summary);
    }
    
    private void updateVoteSummary(String meetingId, String slotId) {
        List<Vote> meetingVotes = votes.get(meetingId);
        if (meetingVotes == null) return;
        
        int yes = 0, no = 0, maybe = 0;
        
        // Count votes for this specific slot
        for (Vote v : meetingVotes) {
            if (v.getSlotId() != null && v.getSlotId().equals(slotId) && v.getAvailability() != null) {
                switch (v.getAvailability()) {
                    case TRUE:
                        yes++;
                        break;
                    case FALSE:
                        no++;
                        break;
                    case MAYBE:
                        maybe++;
                        break;
                }
            }
        }
        
        // Store the summary
        Map<String, MeetingVoteSummary> slotSummaries = voteSummaries
            .computeIfAbsent(meetingId, k -> new ConcurrentHashMap<>());
        
        MeetingVoteSummary summary = new MeetingVoteSummary();
        summary.setSlotId(slotId);
        summary.setYesVotes(yes);
        summary.setNoVotes(no);
        summary.setMaybeVotes(maybe);
        
        slotSummaries.put(slotId, summary);
    }
}