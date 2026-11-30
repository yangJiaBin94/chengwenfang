package com.chengwenfang.identity.facade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/**
 * OwnerContext.runAs：空白 owner 失败封闭。
 */
class OwnerContextRunAsTest {

  @Test
  void blankOwnerThrows() {
    assertThrows(IllegalArgumentException.class, () -> OwnerContext.runAs(null, () -> {}));
    assertThrows(IllegalArgumentException.class, () -> OwnerContext.runAs("  ", () -> {}));
  }

  @Test
  void setsAndClearsOwner() {
    assertNull(OwnerContext.get());
    OwnerContext.runAs("user-x", () -> assertEquals("user-x", OwnerContext.get()));
    assertNull(OwnerContext.get());
  }

  @Test
  void wrapWithoutBoundOwnerThrowsImmediately() {
    assertThrows(IllegalArgumentException.class, () -> OwnerContext.wrap(() -> {}));
  }
}
