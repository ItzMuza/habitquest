import { createContext, useCallback, useContext, useState } from 'react';
import Icon from './components/Icon';

const ToastContext = createContext(null);

/** Small messages in the corner. Unlocked achievements get their own, more festive toast. */
export function ToastProvider({ children }) {
  const [items, setItems] = useState([]);

  const remove = (id) => setItems((list) => list.filter((t) => t.id !== id));

  const push = useCallback((item) => {
    const id = Math.random().toString(36).slice(2);
    setItems((list) => [...list, { ...item, id }]);
    setTimeout(() => remove(id), item.kind === 'achievement' ? 6000 : 4000);
  }, []);

  const success = useCallback((message) => push({ kind: 'success', message }), [push]);
  const achievements = useCallback(
    (list = []) => list.forEach((a) => push({ kind: 'achievement', achievement: a })),
    [push],
  );

  return (
    <ToastContext.Provider value={{ success, achievements }}>
      {children}
      <div className="toasts" aria-live="polite">
        {items.map((t) =>
          t.kind === 'achievement' ? (
            <div className="toast toast-achievement" key={t.id} onClick={() => remove(t.id)}>
              <span className="toast-ico"><Icon name={t.achievement.icon} /></span>
              <div>
                <div className="eyebrow">ACHIEVEMENT UNLOCKED</div>
                <b>{t.achievement.title}</b>
                <div className="small muted">
                  {t.achievement.description}
                  {t.achievement.rewardXp > 0 && ` · +${t.achievement.rewardXp} XP`}
                </div>
              </div>
            </div>
          ) : (
            <div className="toast" key={t.id} onClick={() => remove(t.id)}>{t.message}</div>
          ),
        )}
      </div>
    </ToastContext.Provider>
  );
}

export const useToast = () => useContext(ToastContext);
