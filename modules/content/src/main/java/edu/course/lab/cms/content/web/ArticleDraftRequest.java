
package edu.course.lab.cms.content.web;

import edu.course.lab.cms.content.model.VisibilityScope;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ArticleDraftRequest {
    @NotBlank
    @Size(max = 200)
    private String title;

    @NotBlank
    private String body;

    @NotNull
    private Long categoryId;

    @NotNull
    private VisibilityScope visibility;

    private Long targetLabTypeId;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public VisibilityScope getVisibility() {
        return visibility;
    }

    public void setVisibility(VisibilityScope visibility) {
        this.visibility = visibility;
    }

    public Long getTargetLabTypeId() {
        return targetLabTypeId;
    }

    public void setTargetLabTypeId(Long targetLabTypeId) {
        this.targetLabTypeId = targetLabTypeId;
    }
}
