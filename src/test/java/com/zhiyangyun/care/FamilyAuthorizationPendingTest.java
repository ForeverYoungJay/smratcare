package com.zhiyangyun.care;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.zhiyangyun.care.elder.entity.ElderFamily;
import com.zhiyangyun.care.elder.support.FamilyAuthorization;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class FamilyAuthorizationPendingTest {

  @Test
  void selfServiceBindingStaysClosedUntilAdminAuthorizes() {
    LocalDate today = LocalDate.of(2026, 11, 23);
    ElderFamily relation = new ElderFamily();
    relation.setValidUntil(FamilyAuthorization.PENDING_REVIEW);

    assertTrue(FamilyAuthorization.pending(relation));
    assertFalse(FamilyAuthorization.active(relation, today));

    // AdminFamilyController.authorize 写入授权时间并覆盖有效期
    relation.setAuthorizedAt(LocalDateTime.of(2026, 11, 23, 9, 0));
    relation.setValidUntil(null);
    assertFalse(FamilyAuthorization.pending(relation));
    assertTrue(FamilyAuthorization.active(relation, today));
  }

  @Test
  void legacyAndExpiredBindingsAreNotPending() {
    ElderFamily legacy = new ElderFamily();
    assertFalse(FamilyAuthorization.pending(legacy));

    ElderFamily expired = new ElderFamily();
    expired.setValidUntil(LocalDate.of(2026, 1, 1));
    expired.setAuthorizedAt(LocalDateTime.of(2025, 1, 1, 0, 0));
    assertFalse(FamilyAuthorization.pending(expired));
  }
}
