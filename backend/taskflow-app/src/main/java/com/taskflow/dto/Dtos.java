package com.taskflow.dto;
import jakarta.validation.constraints.*;
import java.io.Serializable; import java.time.Instant; import java.util.List; import java.util.Map;
/** API DTOs as Java 21 records. Serializable so they can live in the Redis cache. */
public final class Dtos{
 private Dtos(){}
 public record UserDto(Long id,String name,String email) implements Serializable{}
 public record AuthResponse(String accessToken,String refreshToken,UserDto user) implements Serializable{}
 public record RegisterRequest(@NotBlank @Size(max=100) String name,@Email @NotBlank @Size(max=254) String email,@Size(min=8,max=100) String password){}
 public record LoginRequest(@Email @NotBlank @Size(max=254) String email,@NotBlank @Size(max=100) String password){}
 public record RefreshRequest(@NotBlank String refreshToken){}
 public record WorkspaceRequest(@NotBlank @Size(max=120) String name){}
 public record WorkspaceDto(Long id,String name,String slug,String role,long memberCount,long projectCount,Instant createdAt) implements Serializable{}
 public record MemberDto(Long userId,String name,String email,String role,Instant joinedAt) implements Serializable{}
 public record InviteRequest(@Email @NotBlank @Size(max=254) String email,String role){}
 public record InviteDto(Long id,String email,String role,String token,String status,Instant expiresAt) implements Serializable{}
 public record RoleRequest(@NotBlank String role){}
 public record AcceptInviteRequest(@NotBlank String token){}
 public record LabelRequest(@NotBlank @Size(max=60) String name,@Size(max=32) String color){}
 public record LabelDto(Long id,String name,String color) implements Serializable{}
 public record ProjectRequest(@NotBlank @Size(max=120) String name,@Size(max=16) String key,@Size(max=2000) String description,@Size(max=32) String color){}
 public record ProjectPatchRequest(@Size(max=120) String name,@Size(max=16) String key,@Size(max=2000) String description,@Size(max=32) String color){}
 public record ProjectDto(Long id,String name,String key,String description,String color,long issueCount,long openIssueCount,Instant createdAt) implements Serializable{}
 public record IssueCreateRequest(@NotNull Long projectId,@NotBlank @Size(max=300) String title,@Size(max=10000) String description,String status,String priority,Long assigneeId,Instant dueDate,@Size(max=50) List<Long> labelIds){}
 public record IssuePatchRequest(@Size(max=300) String title,@Size(max=10000) String description,String status,String priority,Long assigneeId,Instant dueDate,@Size(max=50) List<Long> labelIds,Long version){}
 public record IssueDto(Long id,Long projectId,String projectKey,String projectName,String title,String description,String status,String priority,
   Long assigneeId,String assigneeName,Long reporterId,String reporterName,Instant dueDate,List<Long> labelIds,List<LabelDto> labels,
   long commentCount,Long version,Instant createdAt,Instant updatedAt) implements Serializable{}
 public record CommentRequest(@NotBlank @Size(max=5000) String body){}
 public record CommentDto(Long id,Long authorId,String authorName,String body,Instant createdAt) implements Serializable{}
 public record AttachmentDto(Long id,String fileName,String contentType,long sizeBytes,String uploadedByName,Instant createdAt) implements Serializable{}
 public record AuditDto(Long id,String action,String detail,String actorName,Instant createdAt) implements Serializable{}
 public record IssueDetailDto(Long id,Long projectId,String projectKey,String projectName,String title,String description,String status,String priority,
   Long assigneeId,String assigneeName,Long reporterId,String reporterName,Instant dueDate,List<Long> labelIds,List<LabelDto> labels,
   long commentCount,Long version,Instant createdAt,Instant updatedAt,
   List<CommentDto> comments,List<AttachmentDto> attachments,List<AuditDto> audit) implements Serializable{}
 public record DashboardDto(long totalProjects,long totalIssues,long openIssues,long doneIssues,long overdueIssues,
   Map<String,Long> byStatus,Map<String,Long> byPriority,List<AuditDto> recentActivity) implements Serializable{}
 public record NotificationDto(Long id,String title,String body,boolean read,Instant createdAt) implements Serializable{}
 public record PageDto<T>(List<T> content,long totalElements,int totalPages,int number,int size) implements Serializable{}
}
