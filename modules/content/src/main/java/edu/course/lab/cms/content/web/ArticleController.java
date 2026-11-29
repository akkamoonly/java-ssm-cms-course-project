
package edu.course.lab.cms.content.web;

import edu.course.lab.cms.content.service.ArticleQueryService;
import edu.course.lab.cms.content.support.ContentAuth;
import edu.course.lab.cms.platform.api.ApiResponse;
import edu.course.lab.cms.platform.api.PageResult;
import edu.course.lab.cms.platform.audit.AuditFilter;
import jakarta.validation.Valid;
import java.beans.PropertyEditorSupport;
import java.time.LocalDateTime;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/articles")
public class ArticleController {
    private final ArticleQueryService articles;
    private final ContentAuth auth;

    public ArticleController(ArticleQueryService articles, ContentAuth auth) {
        this.articles = articles;
        this.auth = auth;
    }

    @InitBinder
    void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(LocalDateTime.class, new PropertyEditorSupport() {
            @Override
            public void setAsText(String text) {
                setValue(text == null || text.isEmpty() ? null : AuditFilter.parseUtcTimestamp(text));
            }
        });
    }

    @GetMapping
    public ApiResponse<PageResult<ArticleView>> list(@Valid @ModelAttribute ArticleSearchQuery query) {
        return ApiResponse.success(articles.listVisible(auth.requireUser(), query));
    }

    @GetMapping("/{articleId}")
    public ApiResponse<ArticleView> detail(@PathVariable("articleId") long articleId) {
        return ApiResponse.success(articles.getVisible(auth.requireUser(), articleId));
    }
}
