import { ComponentFixture, TestBed } from '@angular/core/testing';
import { TutorChat } from './tutor-chat';

describe('TutorChat', () => {
  let component: TutorChat;
  let fixture: ComponentFixture<TutorChat>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [TutorChat],
    }).compileComponents();

    fixture = TestBed.createComponent(TutorChat);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
