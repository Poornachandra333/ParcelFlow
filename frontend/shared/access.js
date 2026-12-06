export function hasAllowedRole(userRole, allowedRoles) {
  if (!Array.isArray(allowedRoles)) return true;
  return allowedRoles.includes(userRole);
}
