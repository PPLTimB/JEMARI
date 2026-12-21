
package com.jemari.digitalreadiness.dto;

import java.util.List;

public class DigitalReadinessQuestionResponse {

    private String questionCode;
    private String aspect;
    private String question;
    private List<Option> options;

    public DigitalReadinessQuestionResponse() {
    }

    public DigitalReadinessQuestionResponse(
            String questionCode,
            String aspect,
            String question,
            List<Option> options) {

        this.questionCode = questionCode;
        this.aspect = aspect;
        this.question = question;
        this.options = options;
    }

    public String getQuestionCode() {
        return questionCode;
    }

    public String getAspect() {
        return aspect;
    }

    public String getQuestion() {
        return question;
    }

    public List<Option> getOptions() {
        return options;
    }

    public static class Option {

        private String answerValue;
        private Integer score;

        public Option(String answerValue, Integer score) {
            this.answerValue = answerValue;
            this.score = score;
        }

        public String getAnswerValue() {
            return answerValue;
        }

        public Integer getScore() {
            return score;
        }
    }
}
