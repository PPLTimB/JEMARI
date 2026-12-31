
package com.jemari.digitalreadiness.dto;

import java.util.List;

public class DigitalReadinessAssessmentRequest {

    private List<DigitalReadinessAnswerRequest> answers;

    public List<DigitalReadinessAnswerRequest> getAnswers() {
        return answers;
    }

    public void setAnswers(List<DigitalReadinessAnswerRequest> answers) {
        this.answers = answers;
    }
}
