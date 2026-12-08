import { useEffect } from 'react';
import { useDispatch } from 'react-redux';
import { bootstrapSession, configureSessionEffects, listenForSessionInvalidation } from '../store/sessionEffects';
import { bootstrapping } from '../store/sessionSlice';
export function SessionBootstrap({ children, resolve }) {
  const dispatch = useDispatch();
  useEffect(() => {
    dispatch(bootstrapping({ generation: 0 }));
    const cleanupEffects = configureSessionEffects(dispatch);
    bootstrapSession(dispatch, resolve);
    const cleanupStorage = listenForSessionInvalidation(dispatch);
    return () => { cleanupEffects(); cleanupStorage(); };
  }, [dispatch, resolve]);
  return children;
}
