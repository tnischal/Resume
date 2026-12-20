// Resume content, taken from Nischal_Timsina_Resume.docx. Edit here to update the homepage.

export const profile = {
  name: 'Nischal Timsina',
  title: 'Software Engineer',
  location: 'Euless, TX',
  email: 'itstnischal@gmail.com',
  linkedin: 'https://www.linkedin.com/in/nischal-timsina-11a3bb24b/',
  // Phone is on the PDF resume but left off the public site on purpose.
  tagline: 'Java · Spring Boot · Microservices · Kafka · AWS · moving into applied AI',
  summary:
    'Software Engineer with 4+ years of experience designing and delivering scalable enterprise applications using Java, Spring Boot, Microservices, Apache Kafka, AWS, and distributed systems. Experienced in building high volume REST APIs, event driven platforms, cloud native services, and automated CI/CD pipelines. Strong background in backend engineering, system integration, application security, performance optimization, observability, and production support.',
}

export const highlights = [
  { value: '4+', label: 'years building enterprise systems' },
  { value: '45s → <5s', label: 'report generation after SQL tuning' },
  { value: '0', label: 'downtime during MongoDB migration' },
  { value: 'Real-time', label: 'Kafka telemetry replacing batch jobs' },
]

export const skills: { group: string; items: string[] }[] = [
  { group: 'Languages', items: ['Java (8/11/17)', 'SQL', 'JavaScript', 'TypeScript'] },
  { group: 'Backend & Frameworks', items: ['Spring Boot', 'Spring MVC', 'Spring Cloud', 'Spring Data JPA', 'Spring Security', 'Hibernate', 'REST APIs', 'Microservices', 'OAuth 2.0'] },
  { group: 'Event-Driven & Distributed', items: ['Apache Kafka', 'Event-Driven Architecture', 'CQRS', 'Circuit Breakers', 'Resilience4j'] },
  { group: 'AWS', items: ['ECS Fargate', 'EC2', 'ECR', 'VPC', 'S3', 'SNS', 'SQS', 'Lambda', 'CloudWatch', 'CloudFormation', 'Secrets Manager', 'Parameter Store', 'IAM'] },
  { group: 'Containers', items: ['Docker', 'Kubernetes', 'Amazon EKS'] },
  { group: 'Databases', items: ['MongoDB', 'Oracle', 'MySQL', 'PostgreSQL', 'Redis'] },
  { group: 'Frontend', items: ['ReactJS', 'JavaScript', 'JSX', 'Tailwind CSS', 'HTML5', 'CSS3'] },
  { group: 'DevOps & CI/CD', items: ['Docker', 'Jenkins', 'AWS CodePipeline', 'Maven', 'Git', 'Bitbucket', 'Infrastructure as Code'] },
  { group: 'Testing & Observability', items: ['JUnit 5', 'Mockito', 'Testcontainers', 'JMeter', 'SonarQube', 'Prometheus', 'Grafana', 'CloudWatch'] },
  { group: 'Practices', items: ['Agile Scrum', 'SDLC'] },
]

export type Job = {
  role: string
  company: string
  location: string
  period: string
  bullets: string[]
  environment: string
}

export const experience: Job[] = [
  {
    role: 'Software Developer',
    company: 'Ryder System, Inc.',
    location: 'Michigan, USA',
    period: 'May 2023 – Present',
    bullets: [
      'Architected and shipped multiple cloud-native microservices in Java and Spring Boot, breaking down a monolithic platform into independently deployable services to reduce deployment risk and enable faster release cycles.',
      'Designed and delivered REST API endpoints at scale, applying caching strategies and database query optimization to significantly improve response latency.',
      'Built the Kafka event-streaming backbone for shipment and fleet telemetry, replacing batch jobs with real-time event processing to provide immediate data freshness.',
      'Applied CQRS and idempotent-consumer patterns to eliminate duplicate-processing defects and allow read models to scale independently during peak volume periods.',
      'Containerized services with Docker and deployed to AWS ECS Fargate through ECR, optimizing resource allocation and reducing infrastructure costs.',
      'Automated AWS infrastructure provisioning with CloudFormation (VPC, EC2, ECR, CloudWatch, Secrets Manager), dramatically reducing environment setup time.',
      'Led a large-scale database migration to MongoDB using dual-write and backfill strategies, achieving zero downtime while improving read performance for document-oriented queries.',
      'Strengthened security using Spring Security and OAuth 2.0, standardizing authentication across internal services and resolving audit findings.',
      'Automated CI/CD pipelines with Jenkins and AWS CodePipeline, integrating testing, static analysis, and deployments to improve consistency and reduce manual effort.',
      'Implemented comprehensive automated testing (JUnit 5, Mockito, Testcontainers) with SonarQube quality gates to maintain code quality standards.',
      'Set up monitoring and alerting with Prometheus, Grafana, and CloudWatch, reducing incident response time and improving system visibility.',
      'Built ReactJS operational dashboards providing internal users with real-time visibility, replacing manual spreadsheet-based reporting.',
    ],
    environment: 'Java 17, Spring Boot, Kafka, MongoDB, Redis, React, Docker, AWS ECS Fargate, Jenkins',
  },
  {
    role: 'Java Developer',
    company: 'CodStack Nepal',
    location: 'Kathmandu, Nepal',
    period: 'Feb 2022 – Dec 2022',
    bullets: [
      'Delivered RESTful backend services in Java and Spring Boot with Spring Data JPA, Hibernate, and Oracle, owning features end to end across requirements, design, development, testing, deployment, and production support.',
      'Optimized SQL and PL/SQL procedures, functions, and indexing strategies, cutting report generation from 45 s to under 5 s and removing a recurring nightly batch bottleneck.',
      'Designed stateless, loosely coupled service components using dependency injection and established design patterns including DAO, Factory, and Singleton, reducing duplicated code by 35 percent and improving application testability.',
      'Implemented Spring Cloud resilience (service discovery, centralized configuration, client-side load balancing, and circuit breakers), preventing cascading failures during downstream outages.',
      'Documented REST endpoints using Swagger/OpenAPI and developed JUnit regression suites, improving API discoverability and reducing integration issues between backend and consuming applications.',
      'Automated builds and dependency management with Maven, collaborating through Bitbucket and Agile Scrum with 2-week delivery cadence.',
    ],
    environment: 'Java, Spring Boot, Spring Data JPA, Hibernate, Spring Cloud',
  },
]

export const education = {
  degree: 'Bachelor of Technology',
  school: 'National Institute of Technology, Warangal',
  location: 'India',
  date: 'August 2018',
}
