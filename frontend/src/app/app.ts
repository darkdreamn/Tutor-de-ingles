import { Component, signal } from '@angular/core';
import { TutorChat } from './tutor-chat/tutor-chat';

@Component({
  imports: [ TutorChat],
  selector: 'app-root',
  styleUrl: './app.scss',
  templateUrl: './app.html',
})
export class App {
  protected readonly title = signal('frontend');
}
