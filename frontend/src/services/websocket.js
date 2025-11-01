import SockJS from 'sockjs-client';
import { Client } from '@stomp/stompjs';

class WebSocketService {
  constructor() {
    this.client = null;
    this.isConnected = false;
    this.subscriptions = new Map();
    this.reconnectAttempts = 0;
    this.maxReconnectAttempts = 5;
  }

  connect(userId, onMessage, onError) {
    if (this.isConnected && this.client && this.client.active) {
      return;
    }

    const serverUrl = process.env.REACT_APP_WS_URL || 'http://localhost:8080';
    
    // Use SockJS for WebSocket connection
    const socket = new SockJS(`${serverUrl}/ws`);
    this.client = new Client({
      webSocketFactory: () => socket,
      debug: (str) => {
        console.log('STOMP:', str);
      },
      reconnectDelay: 5000,
      heartbeatIncoming: 4000,
      heartbeatOutgoing: 4000,
      onConnect: () => {
        console.log('WebSocket connected');
        this.isConnected = true;
        this.reconnectAttempts = 0;
        
        // Subscribe to user-specific notifications
        const subscription = this.client.subscribe(
          `/topic/notifications/${userId}`,
          (message) => {
            try {
              const data = JSON.parse(message.body);
              console.log('Received notification:', data);
              if (onMessage) {
                onMessage(data);
              }
            } catch (error) {
              console.error('Failed to parse WebSocket message:', error);
            }
          }
        );
        
        this.subscriptions.set(`/topic/notifications/${userId}`, subscription);
      },
      onDisconnect: () => {
        console.log('WebSocket disconnected');
        this.isConnected = false;
      },
      onStompError: (frame) => {
        console.error('WebSocket STOMP error:', frame);
        if (onError) {
          onError(frame);
        }
      },
      onWebSocketClose: () => {
        console.log('WebSocket closed, attempting to reconnect...');
        this.isConnected = false;
        this.reconnectAttempts++;
        if (this.reconnectAttempts < this.maxReconnectAttempts) {
          setTimeout(() => {
            this.connect(userId, onMessage, onError);
          }, 5000);
        } else {
          console.error('Max reconnect attempts reached');
        }
      }
    });

    this.client.activate();
  }

  disconnect() {
    if (this.client) {
      // Unsubscribe from all topics
      this.subscriptions.forEach((subscription) => {
        subscription.unsubscribe();
      });
      this.subscriptions.clear();
      
      this.client.deactivate();
      this.isConnected = false;
      console.log('WebSocket disconnected');
    }
  }

  getIsConnected() {
    return this.isConnected;
  }
}

export default new WebSocketService();
