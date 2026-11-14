package com.babala.backend.entity.embedded;
import jakarta.persistence.Embeddable;
import lombok.Getter; import lombok.Setter;
import java.io.Serializable; import java.util.Objects;
@Getter @Setter @Embeddable
public class UserRoleId implements Serializable {
 private Long userId; private Long roleId;
 @Override public boolean equals(Object o){ if(this==o)return true; if(!(o instanceof UserRoleId x))return false; return Objects.equals(userId,x.userId)&&Objects.equals(roleId,x.roleId); }
 @Override public int hashCode(){return Objects.hash(userId,roleId);}
}
