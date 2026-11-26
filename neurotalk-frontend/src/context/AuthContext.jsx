import { createContext, useContext, useEffect, useState } from 'react';
import { api, tokenStore } from '../api/client.js';

const Ctx = createContext(null);
export const useAuth = () => useContext(Ctx);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(!!tokenStore.get());

  useEffect(() => {
    if (!tokenStore.get()) return;
    api.me().then(setUser).catch(() => tokenStore.clear()).finally(() => setLoading(false));
  }, []);

  const signIn = async (fn, payload) => {
    const response = await fn(payload);
    if (!response?.token || !response?.user) {
      throw new Error('The server returned an incomplete login response. Please check the backend authentication API.');
    }
    tokenStore.set(response.token);
    setUser(response.user);
    return response.user;
  };
  const value = {
    user, loading,
    login: (p) => signIn(api.login, p),
    register: (p) => signIn(api.register, p),
    logout: () => { tokenStore.clear(); setUser(null); },
  };
  return <Ctx.Provider value={value}>{children}</Ctx.Provider>;
}
