package com.justifi.model;

public class MessagePayload {

    // Represents the user query sent to the bot
    public static class UserQuery {
        private String query;

        // Default constructor for Jackson
        public UserQuery() {}

        public UserQuery(String query) {
            this.query = query;
        }

        public String getQuery() {
            return query;
        }

        public void setQuery(String query) {
            this.query = query;
        }
    }

    // Represents the bot's answer to user queries
    public static class UserResponse {
        private String answer;

        public UserResponse() {}

        public UserResponse(String answer) {
            this.answer = answer;
        }

        public String getAnswer() {
            return answer;
        }

        public void setAnswer(String answer) {
            this.answer = answer;
        }
    }

    // Enhanced response that includes similar clauses from vector database
    public static class EnhancedUserResponse {
        private String answer;
        private java.util.List<SimilarClause> similarClauses;

        public EnhancedUserResponse() {}

        public EnhancedUserResponse(String answer, java.util.List<com.justifi.actors.VectorDBActor.SimilarClause> similarClauses) {
            this.answer = answer;
            this.similarClauses = similarClauses.stream()
                .map(sc -> new SimilarClause(sc.clauseId, sc.clauseText, sc.category, sc.similarity))
                .collect(java.util.stream.Collectors.toList());
        }

        public String getAnswer() {
            return answer;
        }

        public void setAnswer(String answer) {
            this.answer = answer;
        }

        public java.util.List<SimilarClause> getSimilarClauses() {
            return similarClauses;
        }

        public void setSimilarClauses(java.util.List<SimilarClause> similarClauses) {
            this.similarClauses = similarClauses;
        }
    }

    // Represents a similar clause found in the vector database
    public static class SimilarClause {
        private String clauseId;
        private String clauseText;
        private String category;
        private float similarity;

        public SimilarClause() {}

        public SimilarClause(String clauseId, String clauseText, String category, float similarity) {
            this.clauseId = clauseId;
            this.clauseText = clauseText;
            this.category = category;
            this.similarity = similarity;
        }

        public String getClauseId() {
            return clauseId;
        }

        public void setClauseId(String clauseId) {
            this.clauseId = clauseId;
        }

        public String getClauseText() {
            return clauseText;
        }

        public void setClauseText(String clauseText) {
            this.clauseText = clauseText;
        }

        public String getCategory() {
            return category;
        }

        public void setCategory(String category) {
            this.category = category;
        }

        public float getSimilarity() {
            return similarity;
        }

        public void setSimilarity(float similarity) {
            this.similarity = similarity;
        }
    }
}
