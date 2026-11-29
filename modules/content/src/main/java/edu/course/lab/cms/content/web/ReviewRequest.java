
package edu.course.lab.cms.content.web;

import edu.course.lab.cms.content.model.ReviewResult;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ReviewRequest {
    @NotNull
    private ReviewResult result;

    @Size(max = 500)
    private String reason;

    public ReviewResult getResult() {
        return result;
    }

    public void setResult(ReviewResult result) {
        this.result = result;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
