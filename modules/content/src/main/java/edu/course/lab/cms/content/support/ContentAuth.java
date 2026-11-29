
package edu.course.lab.cms.content.support;

import edu.course.lab.cms.platform.api.ApiException;
import edu.course.lab.cms.platform.session.CurrentUser;
import edu.course.lab.cms.platform.session.CurrentUserProvider;
import java.util.Optional;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class ContentAuth {
    private final ObjectProvider<CurrentUserProvider> userProvider;

    public ContentAuth(ObjectProvider<CurrentUserProvider> userProvider) {
        this.userProvider = userProvider;
    }

    public CurrentUser requireUser() {
        return Optional.ofNullable(userProvider.getIfAvailable())
                .flatMap(CurrentUserProvider::currentUser)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "请先登录"));
    }

    public CurrentUser requirePermission(String permission) {
        var user = requireUser();
        if (!user.permissions().contains(permission)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "没有操作权限");
        }
        return user;
    }

    public CurrentUser requireAnyPermission(String... permissions) {
        var user = requireUser();
        for (String permission : permissions) {
            if (user.permissions().contains(permission)) {
                return user;
            }
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "没有操作权限");
    }
}
