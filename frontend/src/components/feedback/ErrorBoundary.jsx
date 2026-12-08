import React from 'react';
import { ErrorState } from './ErrorState';
export class ErrorBoundary extends React.Component {
  constructor(props) { super(props); this.state = { error: null }; }
  static getDerivedStateFromError(error) { return { error }; }
  componentDidCatch(error, info) { this.props.onError?.(error, info); }
  render() { if (this.state.error) return this.props.fallback || <ErrorState onRetry={() => this.setState({ error: null })} />; return this.props.children; }
}
