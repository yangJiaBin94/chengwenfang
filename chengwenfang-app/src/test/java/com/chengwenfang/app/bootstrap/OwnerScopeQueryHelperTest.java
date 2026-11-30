package com.chengwenfang.app.bootstrap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.chengwenfang.identity.application.OwnerScopeQueryHelper;
import com.chengwenfang.identity.domain.entity.UserEntity;
import com.chengwenfang.identity.facade.OwnerScope;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * 列表 owner 过滤：含管理员也只看本人。
 */
class OwnerScopeQueryHelperTest {

  @Test
  void applyOwnerEqualsAcceptsAdminWithoutBypassException() {
    OwnerScope ownerScope = mock(OwnerScope.class);
    when(ownerScope.currentUserIsAdmin()).thenReturn(true);
    when(ownerScope.currentOwnerUserId()).thenReturn(Optional.of("user-a"));

    LambdaQueryWrapper<UserEntity> query = new LambdaQueryWrapper<>();
    assertThatCode(() ->
            OwnerScopeQueryHelper.applyOwnerEquals(query, ownerScope, UserEntity::getId))
        .doesNotThrowAnyException();
  }

  @Test
  void applyOwnerEqualsFailClosedWithoutUser() {
    OwnerScope ownerScope = mock(OwnerScope.class);
    when(ownerScope.currentOwnerUserId()).thenReturn(Optional.empty());

    LambdaQueryWrapper<UserEntity> query = new LambdaQueryWrapper<>();
    OwnerScopeQueryHelper.applyOwnerEquals(query, ownerScope, UserEntity::getId);

    assertThat(query.getCustomSqlSegment()).contains("1 = 0");
  }
}
