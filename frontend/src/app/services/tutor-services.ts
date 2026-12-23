import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { TutorMessageRequest, TutorMessageResponse } from '../models/tutor-model';

@Injectable({
    providedIn: 'root',
})
export class TutorService {
    private readonly http = inject(HttpClient);
    private readonly apiUrl = 'http://localhost:8080/api/tutor/message';

    sendMessage(payLoad: TutorMessageRequest): Observable<TutorMessageResponse> {
        return this.http.post<TutorMessageResponse>(this.apiUrl, payLoad);
    }

    speak(text: string, speed = 1.0): Observable<Blob> {
        return this.http.post(
            'http://localhost:8080/api/tutor/tts',
            { text, voice: 'af_sky', speed },
            // { text, voice: 'am_echo', speed },
            // { text, voice: 'am_liam', speed },
            // { text, voice: 'af_aoede', speed },
            // { text, voice: 'af_heart', speed },
            { responseType: 'blob' }
        );
    }
}
