package com.zhiyangyun.care.nursing.support;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.zhiyangyun.care.nursing.entity.CareLevel;
import com.zhiyangyun.care.nursing.mapper.CareLevelMapper;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 护理等级编码转显示名：优先机构配置的名称；未配置时 CARE_2 显示为“2级护理”，不把原始编码给用户看 */
public final class CareLevelNames {
  private static final Pattern CODE = Pattern.compile("^CARE_(\\d+)$");

  private CareLevelNames() {}

  public static String resolve(CareLevelMapper mapper, Long orgId, String code, String blankText) {
    if (code == null || code.isBlank()) {
      return blankText;
    }
    String trimmed = code.trim();
    CareLevel level = mapper.selectOne(Wrappers.lambdaQuery(CareLevel.class)
        .eq(CareLevel::getOrgId, orgId)
        .eq(CareLevel::getIsDeleted, 0)
        .eq(CareLevel::getLevelCode, trimmed)
        .last("LIMIT 1"));
    if (level != null && level.getLevelName() != null && !level.getLevelName().isBlank()) {
      return level.getLevelName();
    }
    return fallback(trimmed);
  }

  static String fallback(String code) {
    Matcher matcher = CODE.matcher(code);
    return matcher.matches() ? matcher.group(1) + "级护理" : code;
  }
}
