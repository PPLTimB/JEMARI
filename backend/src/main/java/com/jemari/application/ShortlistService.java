
package com.jemari.application;

import com.jemari.application.dto.ApplicantResponse;
import com.jemari.application.dto.ShortlistResponse;

import java.util.List;

public interface ShortlistService {

    List<ApplicantResponse> getApplicantsByRequest(
            String userEmail, Long requestId);

    ShortlistResponse addToShortlist(String userEmail, Long applicationId);

    List<ShortlistResponse> getMyShortlists(String userEmail);

    ShortlistResponse getShortlistById(String userEmail, Long shortlistId);

    ShortlistResponse updateShortlistNotes(
            String userEmail, Long shortlistId, String notes);

    void removeFromShortlist(String userEmail, Long shortlistId);
}
