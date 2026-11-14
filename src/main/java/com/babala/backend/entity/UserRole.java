package com.babala.backend.entity;
import com.babala.backend.entity.embedded.UserRoleId;
import jakarta.persistence.*; import lombok.Getter; import lombok.Setter;
@Getter @Setter @Entity @Table(name="user_roles")
public class UserRole {
 @EmbeddedId private UserRoleId id=new UserRoleId();
 @MapsId("userId") @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="user_id",nullable=false) private User user;
 @MapsId("roleId") @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="role_id",nullable=false) private Role role;
}
