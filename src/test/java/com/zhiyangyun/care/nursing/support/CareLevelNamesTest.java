package com.zhiyangyun.care.nursing.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.zhiyangyun.care.nursing.entity.CareLevel;
import com.zhiyangyun.care.nursing.mapper.CareLevelMapper;
import org.junit.jupiter.api.Test;

class CareLevelNamesTest {

  @Test
  void prefersConfiguredNameThenReadableFallback() {
    CareLevelMapper mapper = mock(CareLevelMapper.class);
    CareLevel level = new CareLevel();
    level.setLevelName("二级护理（半护理）");
    when(mapper.selectOne(any())).thenReturn(level);
    assertEquals("二级护理（半护理）", CareLevelNames.resolve(mapper, 1L, "CARE_2", "待评估"));

    when(mapper.selectOne(any())).thenReturn(null);
    assertEquals("2级护理", CareLevelNames.resolve(mapper, 1L, "CARE_2", "待评估"));
    assertEquals("特级", CareLevelNames.resolve(mapper, 1L, "特级", "待评估"));
    assertEquals("待评估", CareLevelNames.resolve(mapper, 1L, " ", "待评估"));
  }
}
