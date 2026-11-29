
package edu.course.lab.cms.content.web;

import edu.course.lab.cms.content.ContentPermissions;
import edu.course.lab.cms.content.service.ArticleCommandGateway;
import edu.course.lab.cms.content.service.ArticleCommandService;
import edu.course.lab.cms.content.service.ArticleQueryService;
import edu.course.lab.cms.content.support.ContentAuth;
import edu.course.lab.cms.platform.api.ApiResponse;
import edu.course.lab.cms.platform.api.PageResult;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/articles")
public class AdminArticleController {
    private final ArticleCommandService commands;
    private final ArticleCommandGateway auditedCommands;
    private final ArticleQueryService queries;
    private final ContentAuth auth;

    public AdminArticleController(ArticleCommandService commands, ArticleCommandGateway auditedCommands,
            ArticleQueryService queries, ContentAuth auth) {
        this.commands = commands;
        this.auditedCommands = auditedCommands;
        this.queries = queries;
        this.auth = auth;
    }

    @GetMapping
    public ApiResponse<PageResult<ArticleView>> list(@Valid @ModelAttribute AdminArticleQuery query) {
        var user = auth.requireAnyPermission(
                ContentPermissions.ARTICLE_CREATE,
                ContentPermissions.ARTICLE_SUBMIT,
                ContentPermissions.ARTICLE_REVIEW,
                ContentPermissions.ARTICLE_PUBLISH);
        return ApiResponse.success(queries.listAdmin(user, query));
    }

    @GetMapping("/{articleId}")
    public ApiResponse<ArticleView> detail(@PathVariable("articleId") long articleId) {
        var user = auth.requireAnyPermission(
                ContentPermissions.ARTICLE_CREATE,
                ContentPermissions.ARTICLE_SUBMIT,
                ContentPermissions.ARTICLE_REVIEW,
                ContentPermissions.ARTICLE_PUBLISH);
        return ApiResponse.success(queries.getAdmin(user, articleId));
    }

    @PostMapping
    public ApiResponse<ArticleView> create(@Valid @RequestBody ArticleDraftRequest request) {
        var user = auth.requirePermission(ContentPermissions.ARTICLE_CREATE);
        return ApiResponse.success(commands.create(user, request));
    }

    @PutMapping("/{articleId}")
    public ApiResponse<ArticleView> update(
            @PathVariable("articleId") long articleId,
            @Valid @RequestBody ArticleDraftRequest request) {
        var user = auth.requirePermission(ContentPermissions.ARTICLE_CREATE);
        return ApiResponse.success(commands.update(user, articleId, request));
    }

    @DeleteMapping("/{articleId}")
    public ApiResponse<Void> delete(@PathVariable("articleId") long articleId) {
        var user = auth.requirePermission(ContentPermissions.ARTICLE_CREATE);
        commands.delete(user, articleId);
        return ApiResponse.success(null);
    }

    @PostMapping("/{articleId}/submit")
    public ApiResponse<ArticleView> submit(@PathVariable("articleId") long articleId) {
        var user = auth.requirePermission(ContentPermissions.ARTICLE_SUBMIT);
        return ApiResponse.success(commands.submit(user, articleId));
    }

    @PostMapping("/{articleId}/review")
    public ApiResponse<ArticleView> review(
            @PathVariable("articleId") long articleId,
            @Valid @RequestBody ReviewRequest request) {
        var user = auth.requirePermission(ContentPermissions.ARTICLE_REVIEW);
        return ApiResponse.success(auditedCommands.review(user, articleId, request));
    }

    @PostMapping("/{articleId}/publish")
    public ApiResponse<ArticleView> publish(@PathVariable("articleId") long articleId) {
        var user = auth.requirePermission(ContentPermissions.ARTICLE_PUBLISH);
        return ApiResponse.success(auditedCommands.publish(user, articleId));
    }

    @PostMapping("/publish-batch")
    public ApiResponse<List<ArticleView>> publishBatch(@Valid @RequestBody PublishBatchRequest request) {
        var user = auth.requirePermission(ContentPermissions.ARTICLE_PUBLISH);
        return ApiResponse.success(auditedCommands.publishBatch(user, request));
    }

    @PostMapping("/{articleId}/offline")
    public ApiResponse<ArticleView> offline(@PathVariable("articleId") long articleId) {
        var user = auth.requirePermission(ContentPermissions.ARTICLE_PUBLISH);
        return ApiResponse.success(auditedCommands.offline(user, articleId));
    }
}
