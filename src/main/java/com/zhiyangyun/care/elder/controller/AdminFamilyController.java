package com.zhiyangyun.care.elder.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zhiyangyun.care.auth.model.Result;
import com.zhiyangyun.care.auth.security.AuthContext;
import com.zhiyangyun.care.elder.entity.ElderFamily;
import com.zhiyangyun.care.elder.entity.ElderProfile;
import com.zhiyangyun.care.elder.entity.FamilyUser;
import com.zhiyangyun.care.elder.mapper.ElderFamilyMapper;
import com.zhiyangyun.care.elder.mapper.ElderMapper;
import com.zhiyangyun.care.elder.mapper.FamilyUserMapper;
import com.zhiyangyun.care.elder.model.FamilyElderItem;
import com.zhiyangyun.care.elder.model.FamilyBindRequest;
import com.zhiyangyun.care.elder.model.FamilyRelationItem;
import com.zhiyangyun.care.elder.model.FamilyUserPageItem;
import com.zhiyangyun.care.elder.model.AdminFamilyUserUpsertRequest;
import com.zhiyangyun.care.elder.service.FamilyService;
import com.zhiyangyun.care.elder.support.FamilyAuthorization;
import com.zhiyangyun.care.family.model.FamilyNotifyCommand;
import com.zhiyangyun.care.family.service.FamilyWechatNotifyService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/family")
public class AdminFamilyController {
  private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(AdminFamilyController.class);
  private final FamilyUserMapper familyUserMapper;
  private final ElderFamilyMapper elderFamilyMapper;
  private final ElderMapper elderMapper;
  private final FamilyService familyService;
  private final FamilyWechatNotifyService familyWechatNotifyService;

  public AdminFamilyController(FamilyUserMapper familyUserMapper,
      ElderFamilyMapper elderFamilyMapper,
      ElderMapper elderMapper,
      FamilyService familyService,
      FamilyWechatNotifyService familyWechatNotifyService) {
    this.familyWechatNotifyService = familyWechatNotifyService;
    this.familyUserMapper = familyUserMapper;
    this.elderFamilyMapper = elderFamilyMapper;
    this.elderMapper = elderMapper;
    this.familyService = familyService;
  }

  @PreAuthorize("hasAnyRole('HR_MINISTER','DIRECTOR','SYS_ADMIN','ADMIN')")
  @GetMapping("/users/page")
  public Result<IPage<FamilyUserPageItem>> page(
      @RequestParam(defaultValue = "1") long pageNo,
      @RequestParam(defaultValue = "20") long pageSize,
      @RequestParam(required = false) String realName,
      @RequestParam(required = false) String phone,
      @RequestParam(required = false) String elderName,
      @RequestParam(required = false) Integer status,
      @RequestParam(required = false) String sortBy,
      @RequestParam(required = false) String sortOrder) {
    Long orgId = AuthContext.getOrgId();

    List<Long> elderFilterFamilyIds = null;
    if (elderName != null && !elderName.isBlank()) {
      List<Long> elderIds = elderMapper.selectList(Wrappers.lambdaQuery(ElderProfile.class)
          .eq(orgId != null, ElderProfile::getOrgId, orgId)
          .eq(ElderProfile::getIsDeleted, 0)
          .like(ElderProfile::getFullName, elderName))
          .stream()
          .map(ElderProfile::getId)
          .toList();
      if (elderIds.isEmpty()) {
        return Result.ok(new Page<>(pageNo, pageSize));
      }
      elderFilterFamilyIds = elderFamilyMapper.selectList(Wrappers.lambdaQuery(ElderFamily.class)
              .eq(orgId != null, ElderFamily::getOrgId, orgId)
              .eq(ElderFamily::getIsDeleted, 0)
              .in(ElderFamily::getElderId, elderIds))
          .stream()
          .map(ElderFamily::getFamilyUserId)
          .distinct()
          .toList();
      if (elderFilterFamilyIds.isEmpty()) {
        return Result.ok(new Page<>(pageNo, pageSize));
      }
    }

    var wrapper = Wrappers.lambdaQuery(FamilyUser.class)
        .eq(orgId != null, FamilyUser::getOrgId, orgId)
        .eq(FamilyUser::getIsDeleted, 0)
        .like(realName != null && !realName.isBlank(), FamilyUser::getRealName, realName)
        .like(phone != null && !phone.isBlank(), FamilyUser::getPhone, phone)
        .eq(status != null, FamilyUser::getStatus, status)
        .in(elderFilterFamilyIds != null, FamilyUser::getId, elderFilterFamilyIds);

    boolean asc = "asc".equalsIgnoreCase(sortOrder);
    if ("realName".equals(sortBy)) {
      wrapper.orderBy(true, asc, FamilyUser::getRealName);
    } else if ("phone".equals(sortBy)) {
      wrapper.orderBy(true, asc, FamilyUser::getPhone);
    } else if ("createTime".equals(sortBy)) {
      wrapper.orderBy(true, asc, FamilyUser::getCreateTime);
    }

    IPage<FamilyUser> page = familyUserMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
    List<Long> familyIds = page.getRecords().stream().map(FamilyUser::getId).toList();
    Map<Long, Long> countMap = new HashMap<>();
    if (!familyIds.isEmpty()) {
      elderFamilyMapper.selectList(Wrappers.lambdaQuery(ElderFamily.class)
              .eq(orgId != null, ElderFamily::getOrgId, orgId)
              .eq(ElderFamily::getIsDeleted, 0)
              .in(ElderFamily::getFamilyUserId, familyIds))
          .forEach(rel -> countMap.merge(rel.getFamilyUserId(), 1L, Long::sum));
    }

    IPage<FamilyUserPageItem> resp = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
    List<FamilyUserPageItem> items = new ArrayList<>();
    for (FamilyUser user : page.getRecords()) {
      FamilyUserPageItem item = new FamilyUserPageItem();
      item.setId(user.getId());
      item.setRealName(user.getRealName());
      item.setPhone(user.getPhone());
      item.setIdCardNo(user.getIdCardNo());
      item.setStatus(user.getStatus());
      item.setElderCount(countMap.getOrDefault(user.getId(), 0L));
      item.setCreateTime(user.getCreateTime());
      items.add(item);
    }
    resp.setRecords(items);
    return Result.ok(resp);
  }

  @PreAuthorize("hasAnyRole('HR_MINISTER','DIRECTOR','SYS_ADMIN','ADMIN')")
  @GetMapping("/relations")
  public Result<List<FamilyRelationItem>> relations(@RequestParam Long elderId) {
    Long orgId = AuthContext.getOrgId();
    List<ElderFamily> relations = elderFamilyMapper.selectList(Wrappers.lambdaQuery(ElderFamily.class)
        .eq(orgId != null, ElderFamily::getOrgId, orgId)
        .eq(ElderFamily::getElderId, elderId)
        .eq(ElderFamily::getIsDeleted, 0));
    if (relations.isEmpty()) {
      return Result.ok(List.of());
    }
    List<Long> familyIds = relations.stream().map(ElderFamily::getFamilyUserId).distinct().toList();
    Map<Long, FamilyUser> userMap = familyUserMapper.selectList(Wrappers.lambdaQuery(FamilyUser.class)
            .eq(orgId != null, FamilyUser::getOrgId, orgId)
            .eq(FamilyUser::getIsDeleted, 0)
            .in(FamilyUser::getId, familyIds))
        .stream()
        .collect(Collectors.toMap(FamilyUser::getId, u -> u, (a, b) -> a));

    List<FamilyRelationItem> items = new ArrayList<>();
    for (ElderFamily relation : relations) {
      FamilyUser user = userMap.get(relation.getFamilyUserId());
      FamilyRelationItem item = new FamilyRelationItem();
      item.setId(relation.getId());
      item.setFamilyUserId(relation.getFamilyUserId());
      item.setRealName(user == null ? null : user.getRealName());
      item.setPhone(user == null ? null : user.getPhone());
      item.setIdCardNo(user == null ? null : user.getIdCardNo());
      item.setRelation(relation.getRelation());
      item.setIsPrimary(relation.getIsPrimary());
      item.setAuthScopes(relation.getAuthScopes());
      item.setValidUntil(relation.getValidUntil());
      item.setAuthorizedByName(relation.getAuthorizedByName());
      item.setAuthorizedAt(relation.getAuthorizedAt());
      items.add(item);
    }
    return Result.ok(items);
  }

  /** 家属端自助提交、待核验的绑定申请；通过用 /relations/{id}/authorization，驳回用 DELETE /relations/{id}?reason= */
  @PreAuthorize("hasAnyRole('HR_MINISTER','DIRECTOR','SYS_ADMIN','ADMIN')")
  @GetMapping("/relations/pending")
  public Result<List<FamilyRelationItem>> pendingRelations() {
    Long orgId = AuthContext.getOrgId();
    List<ElderFamily> relations = elderFamilyMapper.selectList(Wrappers.lambdaQuery(ElderFamily.class)
        .eq(orgId != null, ElderFamily::getOrgId, orgId)
        .eq(ElderFamily::getIsDeleted, 0)
        .eq(ElderFamily::getValidUntil, FamilyAuthorization.PENDING_REVIEW)
        .isNull(ElderFamily::getAuthorizedAt)
        .orderByAsc(ElderFamily::getCreateTime));
    if (relations.isEmpty()) {
      return Result.ok(List.of());
    }
    Map<Long, FamilyUser> users = familyUserMapper.selectBatchIds(
            relations.stream().map(ElderFamily::getFamilyUserId).distinct().toList())
        .stream().collect(Collectors.toMap(FamilyUser::getId, u -> u, (a, b) -> a));
    Map<Long, ElderProfile> elders = elderMapper.selectBatchIds(
            relations.stream().map(ElderFamily::getElderId).distinct().toList())
        .stream().collect(Collectors.toMap(ElderProfile::getId, e -> e, (a, b) -> a));
    List<FamilyRelationItem> items = new ArrayList<>();
    for (ElderFamily relation : relations) {
      FamilyUser user = users.get(relation.getFamilyUserId());
      ElderProfile elder = elders.get(relation.getElderId());
      FamilyRelationItem item = new FamilyRelationItem();
      item.setId(relation.getId());
      item.setFamilyUserId(relation.getFamilyUserId());
      item.setRealName(user == null ? null : user.getRealName());
      item.setPhone(user == null ? null : user.getPhone());
      item.setIdCardNo(user == null ? null : user.getIdCardNo());
      item.setRelation(relation.getRelation());
      item.setIsPrimary(relation.getIsPrimary());
      item.setElderId(relation.getElderId());
      item.setElderName(elder == null ? null : elder.getFullName());
      item.setRemark(relation.getRemark());
      item.setCreateTime(relation.getCreateTime());
      items.add(item);
    }
    return Result.ok(items);
  }

  public record AuthorizationRequest(List<String> scopes, LocalDate validUntil) {}

  /** 逐项核验后授权：健康信息、费用明细、照片分享、代理办理、紧急联系人 */
  @PreAuthorize("hasAnyRole('HR_MINISTER','DIRECTOR','SYS_ADMIN','ADMIN')")
  @PutMapping("/relations/{relationId}/authorization")
  public Result<Void> authorize(@PathVariable Long relationId, @RequestBody AuthorizationRequest request) {
    ElderFamily relation = requireRelation(relationId);
    if (request.validUntil() != null && request.validUntil().isBefore(LocalDate.now())) {
      throw new IllegalArgumentException("授权有效期不能早于今天");
    }
    boolean wasPending = FamilyAuthorization.pending(relation);
    relation.setAuthScopes(FamilyAuthorization.normalize(request.scopes()));
    relation.setValidUntil(request.validUntil());
    relation.setAuthorizedByName(AuthContext.getUsername());
    relation.setAuthorizedAt(LocalDateTime.now());
    // validUntil 为空时也要写回 null（MyBatis-Plus 默认忽略 null 字段）
    elderFamilyMapper.update(relation, Wrappers.lambdaUpdate(ElderFamily.class)
        .set(ElderFamily::getValidUntil, request.validUntil())
        .eq(ElderFamily::getId, relation.getId()));
    if (wasPending) {
      notifyReviewResult(relation, "绑定申请已通过",
          "机构已核验您与长者的关系，现在可以在小程序查看已授权的信息。", "pages/dynamic/index");
    }
    return Result.ok(null);
  }

  private ElderFamily requireRelation(Long relationId) {
    Long orgId = AuthContext.getOrgId();
    ElderFamily relation = elderFamilyMapper.selectById(relationId);
    if (relation == null || !Integer.valueOf(0).equals(relation.getIsDeleted())
        || (orgId != null && !orgId.equals(relation.getOrgId()))) {
      throw new IllegalArgumentException("绑定关系不存在或已撤销");
    }
    return relation;
  }

  @PreAuthorize("hasAnyRole('HR_MINISTER','DIRECTOR','SYS_ADMIN','ADMIN')")
  @PostMapping("/users/upsert")
  public Result<FamilyUserPageItem> upsertUser(@Valid @RequestBody AdminFamilyUserUpsertRequest request) {
    Long orgId = AuthContext.getOrgId();
    String phone = request.getPhone() == null ? "" : request.getPhone().trim();
    String idCardNo = request.getIdCardNo() == null ? "" : request.getIdCardNo().trim();
    String realName = request.getRealName() == null ? "" : request.getRealName().trim();
    if (phone.isEmpty()) {
      throw new IllegalArgumentException("家属手机号不能为空");
    }
    if (idCardNo.isEmpty()) {
      throw new IllegalArgumentException("家属身份证号不能为空");
    }
    if (realName.isEmpty()) {
      throw new IllegalArgumentException("家属姓名不能为空");
    }

    FamilyUser user = familyUserMapper.selectOne(
        Wrappers.lambdaQuery(FamilyUser.class)
            .eq(FamilyUser::getIsDeleted, 0)
            .eq(FamilyUser::getOrgId, orgId)
            .eq(FamilyUser::getPhone, phone)
            .last("LIMIT 1"));
    if (user == null) {
      user = new FamilyUser();
      user.setOrgId(orgId);
      user.setPhone(phone);
      user.setRealName(realName);
      user.setIdCardNo(idCardNo);
      user.setStatus(request.getStatus() == null ? 1 : request.getStatus());
      familyUserMapper.insert(user);
    } else {
      user.setRealName(realName);
      user.setIdCardNo(idCardNo);
      if (request.getStatus() != null) {
        user.setStatus(request.getStatus());
      } else if (user.getStatus() == null) {
        user.setStatus(1);
      }
      familyUserMapper.updateById(user);
    }

    FamilyUserPageItem item = new FamilyUserPageItem();
    item.setId(user.getId());
    item.setRealName(user.getRealName());
    item.setPhone(user.getPhone());
    item.setIdCardNo(user.getIdCardNo());
    item.setStatus(user.getStatus());
    item.setElderCount(0L);
    item.setCreateTime(user.getCreateTime());
    return Result.ok(item);
  }

  @PreAuthorize("hasAnyRole('HR_MINISTER','DIRECTOR','SYS_ADMIN','ADMIN')")
  @GetMapping("/users/{familyUserId}/elders")
  public Result<List<FamilyElderItem>> userElders(@PathVariable Long familyUserId) {
    Long orgId = AuthContext.getOrgId();
    List<ElderFamily> relations = elderFamilyMapper.selectList(Wrappers.lambdaQuery(ElderFamily.class)
        .eq(orgId != null, ElderFamily::getOrgId, orgId)
        .eq(ElderFamily::getFamilyUserId, familyUserId)
        .eq(ElderFamily::getIsDeleted, 0)
        .orderByDesc(ElderFamily::getIsPrimary, ElderFamily::getCreateTime));
    if (relations.isEmpty()) {
      return Result.ok(List.of());
    }
    List<Long> elderIds = relations.stream().map(ElderFamily::getElderId).distinct().toList();
    Map<Long, ElderProfile> elderMap = elderMapper.selectList(Wrappers.lambdaQuery(ElderProfile.class)
            .eq(orgId != null, ElderProfile::getOrgId, orgId)
            .eq(ElderProfile::getIsDeleted, 0)
            .in(ElderProfile::getId, elderIds))
        .stream()
        .collect(Collectors.toMap(ElderProfile::getId, elder -> elder, (a, b) -> a));

    List<FamilyElderItem> items = new ArrayList<>();
    for (ElderFamily relation : relations) {
      ElderProfile elder = elderMap.get(relation.getElderId());
      FamilyElderItem item = new FamilyElderItem();
      item.setElderId(relation.getElderId());
      item.setRelationId(relation.getId());
      item.setAuthScopes(relation.getAuthScopes());
      item.setValidUntil(relation.getValidUntil());
      item.setElderName(elder == null ? null : elder.getFullName());
      item.setRelation(relation.getRelation());
      item.setIsPrimary(relation.getIsPrimary());
      item.setElderStatus(elder == null ? null : elder.getStatus());
      item.setCareLevel(elder == null ? null : elder.getCareLevel());
      item.setAdmissionDate(elder == null || elder.getAdmissionDate() == null ? null : elder.getAdmissionDate().toString());
      items.add(item);
    }
    return Result.ok(items);
  }

  @PreAuthorize("hasAnyRole('HR_MINISTER','DIRECTOR','SYS_ADMIN','ADMIN')")
  @PostMapping("/relations/bind")
  public Result<FamilyRelationItem> bindRelation(@Valid @RequestBody FamilyBindRequest request) {
    if (request.getFamilyUserId() == null || request.getFamilyUserId() <= 0) {
      throw new IllegalArgumentException("家属ID不能为空");
    }
    Long orgId = AuthContext.getOrgId();
    FamilyUser familyUser = familyUserMapper.selectOne(
        Wrappers.lambdaQuery(FamilyUser.class)
            .eq(FamilyUser::getIsDeleted, 0)
            .eq(FamilyUser::getOrgId, orgId)
            .eq(FamilyUser::getId, request.getFamilyUserId())
            .last("LIMIT 1"));
    if (familyUser == null) {
      throw new IllegalArgumentException("家属信息不存在或已失效");
    }
    request.setOrgId(orgId);
    ElderFamily relation = familyService.bindElder(request);
    FamilyRelationItem item = new FamilyRelationItem();
    item.setId(relation.getId());
    item.setFamilyUserId(relation.getFamilyUserId());
    item.setRealName(familyUser.getRealName());
    item.setPhone(familyUser.getPhone());
    item.setIdCardNo(familyUser.getIdCardNo());
    item.setRelation(relation.getRelation());
    item.setIsPrimary(relation.getIsPrimary());
    return Result.ok(item);
  }

  @PreAuthorize("hasAnyRole('HR_MINISTER','DIRECTOR','SYS_ADMIN','ADMIN')")
  @DeleteMapping("/relations/{relationId}")
  public Result<Void> removeRelation(@PathVariable Long relationId,
      @RequestParam(required = false) String reason) {
    Long orgId = AuthContext.getOrgId();
    ElderFamily relation = elderFamilyMapper.selectById(relationId);
    if (relation != null
        && relation.getIsDeleted() != null
        && relation.getIsDeleted() == 0
        && (orgId == null || orgId.equals(relation.getOrgId()))) {
      // 撤销即刻生效：家属端所有查询都按 is_deleted=0 过滤；保留撤销人和原因备查
      relation.setIsDeleted(1);
      relation.setRevokedByName(AuthContext.getUsername());
      relation.setRevokedAt(LocalDateTime.now());
      boolean wasPending = FamilyAuthorization.pending(relation);
      relation.setRevokeReason(reason == null || reason.isBlank() ? "解除绑定" : reason.trim());
      elderFamilyMapper.updateById(relation);
      if (wasPending) {
        notifyReviewResult(relation, "绑定申请未通过", "原因：" + relation.getRevokeReason(), "pages/bind/index");
      }
    }
    return Result.ok(null);
  }

  /** 审核结果推送失败不影响审核本身；推送日志由通知服务记录，可在运维页重试 */
  private void notifyReviewResult(ElderFamily relation, String title, String content, String pagePath) {
    try {
      FamilyNotifyCommand command = new FamilyNotifyCommand();
      command.setOrgId(relation.getOrgId());
      command.setFamilyUserId(relation.getFamilyUserId());
      command.setElderId(relation.getElderId());
      command.setEventType("BINDING_REVIEW");
      command.setLevel("normal");
      command.setTitle(title);
      command.setContent(content);
      command.setPagePath(pagePath);
      familyWechatNotifyService.notifyFamily(command);
    } catch (RuntimeException ex) {
      log.warn("绑定审核结果推送失败 relationId={}", relation.getId(), ex);
    }
  }
}
