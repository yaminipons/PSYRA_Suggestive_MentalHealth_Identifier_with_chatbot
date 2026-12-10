package com.psyra.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configurable thresholds and question weights for PSYRA's emotional assessment scoring algorithm.
 */
@Configuration
@ConfigurationProperties(prefix = "psyra.assessment")
public class AssessmentProperties {

    private double happyMinScore = 20.0;
    private double neutralMinScore = 14.0;
    private QuestionWeights questionWeights = new QuestionWeights();

    public double getHappyMinScore() {
        return happyMinScore;
    }

    public void setHappyMinScore(double happyMinScore) {
        this.happyMinScore = happyMinScore;
    }

    public double getNeutralMinScore() {
        return neutralMinScore;
    }

    public void setNeutralMinScore(double neutralMinScore) {
        this.neutralMinScore = neutralMinScore;
    }

    public QuestionWeights getQuestionWeights() {
        return questionWeights;
    }

    public void setQuestionWeights(QuestionWeights questionWeights) {
        this.questionWeights = questionWeights;
    }

    public static class QuestionWeights {
        private double q1 = 1.0;
        private double q2 = 1.1;
        private double q3 = 0.9;
        private double q4 = 1.2;
        private double q5 = 0.8;

        public double getQ1() {
            return q1;
        }

        public void setQ1(double q1) {
            this.q1 = q1;
        }

        public double getQ2() {
            return q2;
        }

        public void setQ2(double q2) {
            this.q2 = q2;
        }

        public double getQ3() {
            return q3;
        }

        public void setQ3(double q3) {
            this.q3 = q3;
        }

        public double getQ4() {
            return q4;
        }

        public void setQ4(double q4) {
            this.q4 = q4;
        }

        public double getQ5() {
            return q5;
        }

        public void setQ5(double q5) {
            this.q5 = q5;
        }

        public double getWeightForQuestion(int questionNumber) {
            return switch (questionNumber) {
                case 1 -> q1;
                case 2 -> q2;
                case 3 -> q3;
                case 4 -> q4;
                case 5 -> q5;
                default -> 1.0;
            };
        }
    }
}
