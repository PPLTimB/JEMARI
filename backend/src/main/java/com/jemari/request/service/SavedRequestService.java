package com.jemari.request.service;

import com.jemari.request.dto.SaveRequestDto;
import com.jemari.request.dto.SavedRequestResponse;
import com.jemari.request.dto.UpdateSavedRequestNoteDto;

import java.util.List;

public interface SavedRequestService {

    SavedRequestResponse saveRequest(Long userId, SaveRequestDto dto);

    List<SavedRequestResponse> getMySavedRequests(Long userId);

    SavedRequestResponse updateNote(Long userId, Long savedId, UpdateSavedRequestNoteDto dto);

    void deleteSavedRequest(Long userId, Long savedId);
}
