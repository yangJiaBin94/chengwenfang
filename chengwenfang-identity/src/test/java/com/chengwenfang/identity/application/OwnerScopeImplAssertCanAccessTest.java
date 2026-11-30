package com.chengwenfang.identity.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.chengwenfang.common.BusinessException;
import com.chengwenfang.common.ErrorCodes;
import com.chengwenfang.identity.facade.OwnerContext;
import org.junit.jupiter.api.Test;

/**
 * OwnerScope 访问断言：空白 owner 与非本人均拒绝。
 */
class OwnerScopeImplAssertCanAccessTest {

  @Test
  void blankResourceOwnerIsRejected() {
    OwnerScopeImpl ownerScope = new OwnerScopeImpl(null);
    OwnerContext.runAs(
        "user-a",
        () -> {
          BusinessException exception =
              assertThrows(BusinessException.class, () -> ownerScope.assertCanAccess(null));
          assertEquals(ErrorCodes.OWNER_MISMATCH, exception.getCode());
        });
  }

  @Test
  void otherUserOwnerIsRejected() {
    OwnerScopeImpl ownerScope = new OwnerScopeImpl(null);
    OwnerContext.runAs(
        "user-a",
        () -> {
          BusinessException exception =
              assertThrows(BusinessException.class, () -> ownerScope.assertCanAccess("user-b"));
          assertEquals(ErrorCodes.OWNER_MISMATCH, exception.getCode());
        });
  }
}
