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

  protected readonly levels = ['A2', 'B1', 'C1'];
  protected readonly focuses = [
    { value: 'grammar', label: 'Grammar' },
    { value: 'vocabulary', label: 'Vocabulary' },
    { value: 'conversation', label: 'Conversation' },
  ];

  protected selectedLevel = signal<string>('A2');
  protected selectedFocus = signal<string>('grammar');
  protected message = '';
  protected reply = signal<string>('');
  protected errorMessage = signal<string>('');
  protected isLoading = signal<boolean>(false);

  protected selectLevel(level: string) : void {
    this.selectedLevel.set(level);
  }

  protected selectFocus(focus: string) : void {
    this.selectedFocus.set(focus);
  }

  protected sendMessage(): void {
    const trimmed = this.message.trim();
    if (!trimmed || this.isLoading()) {
      return;
    }

    this.isLoading.set(true);
    this.errorMessage.set('');
     
    const payload: TutorMessageRequest = { 
      message: trimmed,
      level: this.selectedLevel(),
      focus: this.selectedFocus(),
    };

    this.tutorService.sendMessage(payload).subscribe({
      next: (res) => {
        this.reply.set(res.reply);
        this.isLoading.set(false);
      },
      error: () => {
        this.errorMessage.set(
          'Não foi possível falar com o tutor. Verifique se o backend e o Ollama estão rodando.'  
        );
        this.isLoading.set(false);
      }      
    });
  }
}
