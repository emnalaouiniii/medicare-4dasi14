import { HttpClient } from '@angular/common/http';
import { inject, Pipe, PipeTransform } from '@angular/core';
import { Observable, of, switchMap } from 'rxjs';

// AsyncPipe cancels pending requests and revokes the old URL on change or destruction.
@Pipe({ name: 'secureMedia', standalone: true })
export class SecureMediaPipe implements PipeTransform {
  private http = inject(HttpClient);
  transform(path?: string | null): Observable<string | null> {
    if (!path?.startsWith('/api/')) return of(null);
    return this.http.get(path, { responseType: 'blob' }).pipe(
      switchMap(blob => new Observable<string | null>(subscriber => {
        if (!['image/png','image/jpeg','image/webp','image/gif','application/pdf'].includes(blob.type)) {
          subscriber.next(null);
          return;
        }
        const url = URL.createObjectURL(blob);
        subscriber.next(url);
        return () => URL.revokeObjectURL(url);
      }))
    );
  }
}
