import { Injectable, effect, inject, untracked } from '@angular/core';
import { Client, StompSubscription } from '@stomp/stompjs';
import { BehaviorSubject, EMPTY, Observable, catchError, startWith, switchMap } from 'rxjs';

import { AuthService } from '../auth/auth.service';
import { NotifyService } from './notify.service';

@Injectable({ providedIn: 'root' })
export class RealtimeService {
  private readonly auth = inject(AuthService);
  private readonly notify = inject(NotifyService);
  private readonly connected = new BehaviorSubject(false);

  private readonly client: Client = new Client({
    // Raw WebSocket transport of the SockJS endpoint.
    brokerURL: `${location.protocol === 'https:' ? 'wss' : 'ws'}://${location.host}/ws/websocket`,
    reconnectDelay: 5000,
    beforeConnect: () => {
      this.client.connectHeaders = { Authorization: `Bearer ${this.auth.token}` };
    },
    onConnect: () => this.connected.next(true),
    onWebSocketClose: () => this.connected.next(false),
  });

  constructor() {
    effect(() => {
      const loggedIn = this.auth.user() !== null;
      untracked(() => (loggedIn ? this.client.activate() : void this.client.deactivate()));
    });
  }

  /**
   * Messages of a destination, across reconnections. Also emits null on each (re)subscription,
   * so that readers fetch again what they may have missed.
   */
  watch<T>(destination: string): Observable<T | null> {
    return new Observable<T | null>((subscriber) => {
      let subscription: StompSubscription | undefined;
      const connection = this.connected.subscribe((connected) => {
        subscription = undefined;
        if (connected) {
          subscription = this.client.subscribe(destination, (message) =>
            subscriber.next(JSON.parse(message.body) as T),
          );
          subscriber.next(null);
        }
      });
      return () => {
        connection.unsubscribe();
        if (this.client.connected) {
          subscription?.unsubscribe();
        }
      };
    });
  }

  /** Data fetched now, then again after each change published on the destination. */
  live<T>(destination: string, fetch: () => Observable<T>): Observable<T> {
    return this.watch(destination).pipe(
      startWith(null),
      switchMap(() =>
        fetch().pipe(
          catchError((error) => {
            this.notify.error(error);
            return EMPTY;
          }),
        ),
      ),
    );
  }
}
