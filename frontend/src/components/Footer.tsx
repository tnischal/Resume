import { profile } from '../data/resume'

export default function Footer() {
  return (
    <footer className="footer">
      <div className="container footer-inner">
        <span>© {new Date().getFullYear()} {profile.name}. Built with Spring Boot + React.</span>
        <span>
          <a href={`mailto:${profile.email}`}>{profile.email}</a> · <a href={profile.linkedin} target="_blank" rel="noreferrer">LinkedIn</a>
        </span>
      </div>
    </footer>
  )
}
