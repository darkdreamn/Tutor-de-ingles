import { TutorMessageRequest } from './../models/tutor-model';
import { Component, ElementRef, effect, viewChild, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TutorService } from '../services/tutor-services';
import { ChatMessage } from './chat-message.model';
import { DomSanitizer, SafeHtml } from '@angular/platform-browser';

@Component({
  selector: 'app-tutor-chat',
  imports: [FormsModule],
  standalone: true,
  templateUrl: './tutor-chat.html',
  styleUrl: './tutor-chat.scss',
})
export class TutorChat {
  private readonly tutorService = inject(TutorService)
  private nextId = 1;
  private chatFeed = viewChild<ElementRef<HTMLElement>>('chatFeed');
  private sanitizer = inject(DomSanitizer);

  protected messages = signal<ChatMessage[]>([]);
  protected readonly levels = ['A2', 'B1', 'B2', 'C1'];
  protected readonly themes = ['Dark', 'Light', 'Purple', 'Ocean'];
  protected readonly focuses = ['Conversation', 'Grammar'];

  protected selectedLevel = signal<string>('A2');
  protected selectedFocus = signal<string>('Conversation');
  protected selectedTheme = signal<string>('Ocean');
  protected message = '';
  protected reply = signal<string>('');
  protected errorMessage = signal<string>('');
  protected isLoading = signal<boolean>(false);
  protected conversationId = signal<string>(crypto.randomUUID());
  protected readonly voices = [
    { id: 'af_sky', label: 'Sky' },
    { id: 'af_heart', label: 'Heart' },
    { id: 'am_echo', label: 'Echo' },
    { id: 'am_liam', label: 'Liam' },
    { id: 'af_aoede', label: 'Aoede' },
  ];
  protected selectedVoice = signal<string>('af_sky');

  constructor() {
    effect(() => {
      this.messages();
      this.isLoading();

      const el = this.chatFeed()?.nativeElement;
      if (!el) {
        return;
      }

      requestAnimationFrame(() => {
        el.scrollTo({
          top: el.scrollHeight,
          behavior: 'smooth',
        });
      });
    });
  }

  formatMessage(text: string): SafeHtml {
    if (!text) return '';

    let escaped = text
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;');

    const parts = escaped.split(/\n?---\n?/);

    const formatBlock = (block: string) =>
      block
        .replace(
          /\*\*Correção:\*\*\s*(.*)/g,
          '<div class="line-correction"><strong class="label-correction">Correção:</strong> <span class="text-correction">$1</span></div>'
        )
        .replace(
          /\*\*Por quê:\*\*\s*(.*)/g,
          '<div class="line-why"><strong class="label-why">Por quê:</strong> <span class="text-why">$1</span></div>'
        )
        .replace(
          /\*\*Dica de gramática:\*\*\s*(.*)/g,
          '<div class="line-grammar"><strong class="label-grammar">Dica de gramática:</strong> <span class="text-grammar">$1</span></div>'
        )
        .replace(
          /\*\*Prática:\*\*\s*(.*)/g,
          '<div class="line-practice"><strong class="label-practice">Prática:</strong> <span class="text-practice">$1</span></div>'
        )
        .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
        .replace(/\*(.+?)\*/g, '<em>$1</em>')
        .replace(/<\/div>\n/g, '</div>')
        .replace(/\n/g, '<br>');

    let formatted = '';
    if (parts.length > 1) {
      formatted =
        `<div class="correction-section">${formatBlock(parts[0].trim())}</div>` +
        `<hr class="tutor-divider" />` +
        `<div class="dialogue-section">${formatBlock(parts.slice(1).join('\n---\n').trim())}</div>`;
    } else {
      formatted = `<div class="dialogue-section">${formatBlock(parts[0].trim())}</div>`;
    }
    return this.sanitizer.bypassSecurityTrustHtml(formatted);
  }

  protected startNewConversation(): void {
    this.conversationId.set(crypto.randomUUID());
    this.messages.set([]);
    this.isLoading.set(false);
    this.reply.set('');
    this.errorMessage.set('');
  }

  protected selectLevel(level: string): void {
    this.selectedLevel.set(level);
  }

  protected selectTheme(theme: string): void {
    this.selectedTheme.set(theme);
  }

  protected selectFocus(focus: string): void {
    this.selectedFocus.set(focus);
  }

  protected sendMessage(): void {
    const text = this.message.trim();

    if (!text || this.isLoading()) {
      return;
    }

    const userMsg: ChatMessage = {
      id: this.nextId++,
      role: 'user',
      content: text,
    };

    this.messages.update((list) => [...list, userMsg]);
    this.isLoading.set(true);
    this.errorMessage.set('');

    const payload: TutorMessageRequest = {
      message: text,
      level: this.selectedLevel(),
      focus: this.selectedFocus(),
      conversationId: this.conversationId(),
      lastTutorMessage: this.getLastTutorContext(),
    };

    this.tutorService.sendMessage(payload).subscribe({
      next: (res) => {
        const assistantMsg: ChatMessage = {
          id: this.nextId++,
          role: 'assistant',
          content: res.reply,
        };

        this.messages.update((list) => [...list, assistantMsg]);
        this.isLoading.set(false);
      },
      error: () => {
        this.errorMessage.set(
          'Não foi possível falar com o tutor. Verifique se o backend e o Ollama estão rodando.'
        );
        this.isLoading.set(false);
      }
    });
    this.message = '';
  }

  protected onEnterKey(event: Event): void {
    const keyboardEvent = event as KeyboardEvent;

    if (keyboardEvent.shiftKey || keyboardEvent.isComposing) {
      return;
    }

    keyboardEvent.preventDefault();

    if (this.isLoading() || !this.message.trim()) {
      return;
    }

    this.sendMessage();
  }

  private getLastTutorContext(): string | undefined {
    const list = this.messages();

    for (let i = list.length - 1; i >= 0; i--) {
      const msg = list[i];
      if (msg.role === 'assistant' && msg.content) {
        const parts = msg.content.split('---');
        const cleanContext = parts[parts.length - 1].trim();
        return cleanContext || undefined;
      }
    }

    return undefined;
  }

  protected selectVoice(voice: string): void {
    this.selectedVoice.set(voice);
  }

  protected playAudio(content: string, speed = 1.0): void {
    this.tutorService.speak(content, speed, this.selectedVoice()).subscribe({
      next: (blob) => {
        const url = URL.createObjectURL(blob);
        const audio = new Audio(url);
        audio.onended = () => URL.revokeObjectURL(url);
        audio.play();
      },
      error: () => {
        this.errorMessage.set('Não foi possível gerar o áudio. Verifique se o Kokoro TTS está rodando.');
      },
    });
  }
}
