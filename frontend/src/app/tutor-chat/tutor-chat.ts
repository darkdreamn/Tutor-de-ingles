import { TutorMessageRequest, TutorMessageResponse } from './../models/tutor-model';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TutorService } from '../services/tutor-services';

@Component({
  selector: 'app-tutor-chat',
  imports: [FormsModule],
  templateUrl: './tutor-chat.html',
  styleUrl: './tutor-chat.scss',
})
export class TutorChat {
  private readonly tutorService = inject(TutorService)

  protected readonly levels = ['A2', 'B1', 'B2', 'C1'];
  protected readonly themes = ['Dark', 'Light', 'Purple', 'Ocean'];
  protected readonly focuses = ['Conversation', 'Grammar'];

  protected selectedLevel = signal<string>('A2');
  protected selectedFocus = signal<string>('Conversation');
  protected selectedTheme = signal<string>('Dark');
  protected message = '';
  protected reply = signal<string>('');
  protected errorMessage = signal<string>('');
  protected isLoading = signal<boolean>(false);

  protected selectLevel(level: string) : void {
    this.selectedLevel.set(level);
  }

  protected selectTheme(theme: string) : void {
    this.selectedTheme.set(theme);
  }

  protected selectFocus(focus: string) : void {
    this.selectedFocus.set(focus);
  }

  protected sendMessage(): void {
    const text = this.message.trim();
    if (!text || this.isLoading()) {
      return;
    }

    this.isLoading.set(true);
    this.errorMessage.set('');
    this.message = '';
     
    const payload: TutorMessageRequest = { 
      message: text,
      level: this.selectedLevel(),
      focus: this.selectedFocus(),
    };

    this.message = '';

    this.tutorService.sendMessage(payload).subscribe({
      next: (res) => {
        this.reply.set(res.reply);
        this.isLoading.set(false);
      },
      error: () => {
        this.errorMessage.set(
          'Não foi possível falar com o tutor. Verifique se o backend e o Ollama estão rodando.'  
        );
        this.message = text;
        this.isLoading.set(false);
      }      
    });
  }

  protected onEnterKey(event: Event): void {
    const keyboardEvent = event as KeyboardEvent;

    if (keyboardEvent.shiftKey || keyboardEvent.isComposing) {
      return;
    }

    keyboardEvent.preventDefault();

    if (this.isLoading() || !this.message.trim()){
      return;
    }

    this.sendMessage();
  }
}
