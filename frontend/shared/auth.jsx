import { createContext, useContext, useEffect, useMemo, useState } from "react";
import { api, clearToken, hasToken, saveToken } from "./api";

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;
    if (!hasToken()) {
      setLoading(false);
      return () => {
        active = false;
      };
    }

    api.get("/api/auth/me")
      .then(({ data }) => {
        if (active) setUser(data);
      })
      .catch(() => {
        clearToken();
        if (active) setUser(null);
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, []);

  async function login(email, password) {
    const { data } = await api.post("/api/auth/login", { email, password });
    saveToken(data.accessToken);
    try {
      const profile = await api.get("/api/auth/me");
      setUser(profile.data);
      return profile.data;
    } catch (error) {
      clearToken();
      setUser(null);
      throw error;
    }
  }

  async function register(fullName, email, password, role = "CUSTOMER") {
    return api.post("/api/auth/register", { fullName, email, password, role });
  }

  function logout() {
    clearToken();
    setUser(null);
  }

  const value = useMemo(() => ({ user, loading, login, register, logout }), [user, loading]);
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const value = useContext(AuthContext);
  if (!value) throw new Error("useAuth must be used inside AuthProvider");
  return value;
}
