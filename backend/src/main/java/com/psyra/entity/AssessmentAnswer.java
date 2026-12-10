package com.psyra.entity;

/**
 * Individual question response embedded within an Assessment document.
 */
public class AssessmentAnswer {

    private Integer questionNumber;
    private String selectedOption;
    private Integer answerScore;

    public AssessmentAnswer() {
    }

    public AssessmentAnswer(Integer questionNumber, String selectedOption, Integer answerScore) {
        this.questionNumber = questionNumber;
        this.selectedOption = selectedOption;
        this.answerScore = answerScore;
    }

    public Integer getQuestionNumber() {
        return questionNumber;
    }

    public void setQuestionNumber(Integer questionNumber) {
        this.questionNumber = questionNumber;
    }

    public String getSelectedOption() {
        return selectedOption;
    }

    public void setSelectedOption(String selectedOption) {
        this.selectedOption = selectedOption;
    }

    public Integer getAnswerScore() {
        return answerScore;
    }

    public void setAnswerScore(Integer answerScore) {
        this.answerScore = answerScore;
    }
}
